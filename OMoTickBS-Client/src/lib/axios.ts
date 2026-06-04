import axios, {
  AxiosHeaders,
  type AxiosError,
  type InternalAxiosRequestConfig
} from 'axios'
import { API_BASE_URL } from '@/constants/env.constants'
import {
  buildApiError,
  SYSTEM_ERROR_HTTP,
  SYSTEM_ERROR_CODES
} from './error-handler'
import type { AuthTokenResponse } from '@/types/auth/auth.dto'
import type { ApiResponse } from '@/types/shared/api.types'
import { toast } from './toast'
import { useAuthStore } from '@/store/auth.store'

/** Shape của auth state được Zustand persist lưu vào localStorage */
interface PersistedAuthState {
  state?: { accessToken?: string }
}

/** Request config mở rộng để đánh dấu request đã retry tránh vòng lặp */
interface RetryableRequestConfig extends InternalAxiosRequestConfig {
  _retry?: boolean
}

/** Một phần tử trong hàng đợi request bị treo khi đang refresh token */
interface QueuedRequest {
  resolve: (token: string) => void
  reject: (err: unknown) => void
}

// ─── Khởi tạo axios instance ──────────────────────────────────────────────

/**
 * Instance axios dùng cho toàn bộ API call.
 * - withCredentials: true → gửi cookie refresh_token theo mọi request
 * - Request interceptor: tự động gắn Bearer accessToken
 * - Response interceptor: silent refresh khi 401, toast lỗi hệ thống
 */
export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 15_000,
  headers: { 'Content-Type': 'application/json' },
  withCredentials: true
})

// ─── Helpers ─────────────────────────────────────────────────────────────

/** Đọc accessToken từ Zustand persist (localStorage). */
function readAccessToken(): string | null {
  try {
    const raw = localStorage.getItem('auth-storage')
    if (!raw) return null
    const parsed = JSON.parse(raw) as PersistedAuthState
    return parsed.state?.accessToken ?? null
  } catch {
    return null
  }
}

/** Ghi accessToken mới vào Zustand persist (localStorage). */
function writeAccessToken(token: string): void {
  try {
    const raw = localStorage.getItem('auth-storage')
    if (!raw) return
    const parsed = JSON.parse(raw) as PersistedAuthState
    parsed.state = { ...parsed.state, accessToken: token }
    localStorage.setItem('auth-storage', JSON.stringify(parsed))
  } catch {
    // ignore: nếu không ghi được, request tiếp theo sẽ tự refresh lại
  }
}

/** Xóa session và chuyển về trang đăng nhập. */
function forceLogout(): void {
  localStorage.removeItem('auth-storage')
  useAuthStore.getState().setSessionExpired(true)
}

// ─── Silent refresh state ────────────────────────────────────────────────

/** Cờ ngăn gọi /auth/refresh nhiều lần song song */
let isRefreshing = false

/** Hàng đợi các request bị treo khi đang refresh */
let pendingQueue: QueuedRequest[] = []

/**
 * Giải phóng hàng đợi sau khi refresh hoàn tất.
 * @param error Lỗi nếu refresh thất bại, null nếu thành công
 * @param token Access token mới nếu thành công, null nếu thất bại
 */
function drainQueue(error: unknown, token: string | null): void {
  pendingQueue.forEach((item) => {
    if (error !== null) {
      item.reject(error)
    } else {
      item.resolve(token as string)
    }
  })
  pendingQueue = []
}

// ─── Request interceptor ──────────────────────────────────────────────────

/**
 * Xử lý header configs cho mọi request.
 */
apiClient.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = readAccessToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }

  if (config.data instanceof FormData) {
    delete config.headers['Content-Type']
  }

  return config
})

// ─── Response interceptor ────────────────────────────────────────────────

/**
 * Instance dành riêng cho /auth/refresh.
 */
// Tách khỏi apiClient để né interceptor gây vòng lặp vô hạn nếu trả về lỗi không phải 401.
const refreshClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 10_000,
  withCredentials: true
})

/**
 * Làm mới access token.
 * @returns {Promise<AuthTokenResponse>} Access token mới.
 */
export async function refreshToken(): Promise<AuthTokenResponse> {
  const response =
    await refreshClient.post<ApiResponse<AuthTokenResponse>>('/auth/refresh')
  return response.data.data!
}

/**
 * Xử lý 401 bằng silent refresh:
 * 1. Nếu đang refresh → xếp request vào hàng đợi, chờ token mới
 * 2. Gọi POST /auth/refresh (cookie tự được gửi qua withCredentials)
 * 3. Thành công → cập nhật localStorage, retry request gốc
 * 4. Thất bại → forceLogout
 */
apiClient.interceptors.response.use(
  (res) => res,
  async (error: AxiosError<{ error?: { code?: string } }>) => {
    const originalRequest = error.config as RetryableRequestConfig | undefined
    const status = error.response?.status

    if (status === 401 && originalRequest && !originalRequest._retry) {
      // Không cần silent refresh khi gặp lỗi ở các routes của auth
      const url = originalRequest.url || ''
      const isAuthAction =
        url.includes('/auth/login') ||
        url.includes('/auth/register') ||
        url.includes('/auth/logout')

      if (url.includes('/auth/refresh')) {
        forceLogout()
        return handleResponseError(error)
      }

      if (isAuthAction) {
        return handleResponseError(error)
      }

      // Đang refresh → xếp hàng chờ token mới
      if (isRefreshing) {
        return new Promise<ReturnType<typeof apiClient>>((resolve, reject) => {
          pendingQueue.push({
            resolve: (token) => {
              originalRequest.headers ??= new AxiosHeaders()
              originalRequest.headers.Authorization = `Bearer ${token}`
              resolve(apiClient(originalRequest))
            },
            reject
          })
        })
      }

      originalRequest._retry = true
      isRefreshing = true

      try {
        const refreshResponse = await refreshToken()
        const refreshedToken = refreshResponse.accessToken

        writeAccessToken(refreshedToken)
        drainQueue(null, refreshedToken)
        originalRequest.headers ??= new AxiosHeaders()
        originalRequest.headers.Authorization = `Bearer ${refreshedToken}`

        return apiClient(originalRequest)
      } catch (refreshErr: unknown) {
        drainQueue(refreshErr, null)
        forceLogout()
        throw buildApiError(refreshErr)
      } finally {
        isRefreshing = false
      }
    }

    return handleResponseError(error)
  }
)

// ─── Helpers: system error filter ───────────────────────────────────────────

/**
 * Build ApiError và toast ngay nếu là lỗi hệ thống.
 * Lỗi nghiệp vụ (4xx có error code cụ thể) được pass qua hook xử lý.
 */
function handleResponseError(error: unknown): never {
  const apiError = buildApiError(error)

  // Đọc từ apiError (buildApiError đã extract) — không cast hay extract lại
  const isNetworkError = !apiError.response
  const isSystemHttpError =
    apiError.httpStatus !== undefined &&
    SYSTEM_ERROR_HTTP.has(apiError.httpStatus)
  const isSystemCodeError =
    apiError.errorCode !== undefined &&
    SYSTEM_ERROR_CODES.has(apiError.errorCode)

  if (isNetworkError || isSystemHttpError || isSystemCodeError) {
    toast.error(apiError.userMessage || 'Đã có lỗi hệ thống xảy ra.')
  }

  throw apiError
}
