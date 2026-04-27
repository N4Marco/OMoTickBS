import axios, {
  AxiosHeaders,
  type AxiosError,
  type InternalAxiosRequestConfig
} from 'axios'
import { getErrorMessage } from '@/constants/error-codes.constants'
import type { ApiResponse } from '@/types/api.types'

/** Shape của auth state được Zustand persist lưu vào localStorage */
interface PersistedAuthState {
  state?: { accessToken?: string }
}

/** Response trả về từ POST /auth/refresh */
interface RefreshTokenResponse {
  accessToken: string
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

/** Lỗi API có gắn thêm thông điệp hiển thị cho người dùng */
export interface ApiError extends AxiosError<{
  error?: { code?: string; message?: string }
}> {
  userMessage: string
}

// ─── Khởi tạo axios instance ──────────────────────────────────────────────

/**
 * Instance axios dùng cho toàn bộ API call.
 * - withCredentials: true → gửi cookie refresh_token theo mọi request
 * - Request interceptor: tự động gắn Bearer accessToken
 * - Response interceptor: silent refresh khi 401, gắn userMessage cho UI
 */
export const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080/api/v1',
  timeout: 15_000,
  headers: { 'Content-Type': 'application/json' },
  withCredentials: true
})

// ─── Helpers ─────────────────────────────────────────────────────────────

/** Đọc accessToken từ Zustand persist (localStorage). Tránh circular import. */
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
  window.location.href = '/auth/login'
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
 * Xử lý 401 bằng silent refresh:
 * 1. Nếu đang refresh → xếp request vào hàng đợi, chờ token mới
 * 2. Gọi POST /auth/refresh (cookie tự được gửi qua withCredentials)
 * 3. Thành công → cập nhật localStorage, retry request gốc
 * 4. Thất bại → forceLogout
 * Gắn userMessage tiếng Việt vào mọi lỗi API để UI hiển thị.
 */
apiClient.interceptors.response.use(
  (res) => res,
  async (
    error: AxiosError<{ error?: { code?: string; message?: string } }>
  ) => {
    const originalRequest = error.config as RetryableRequestConfig | undefined
    const status = error.response?.status
    const errorCode = error.response?.data?.error?.code

    if (status === 401 && originalRequest && !originalRequest._retry) {
      // Tránh vòng lặp vô hạn nếu chính /auth/refresh trả 401
      if (originalRequest.url?.includes('/auth/refresh')) {
        forceLogout()
        return Promise.reject(buildApiError(error, errorCode))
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
        const refreshResponse =
          await apiClient.post<ApiResponse<RefreshTokenResponse>>(
            '/auth/refresh'
          )
        const refreshedToken = refreshResponse.data.data?.accessToken

        if (!refreshedToken) {
          throw new Error('Refresh response không chứa accessToken.')
        }

        writeAccessToken(refreshedToken)
        drainQueue(null, refreshedToken)
        originalRequest.headers ??= new AxiosHeaders()
        originalRequest.headers.Authorization = `Bearer ${refreshedToken}`

        return apiClient(originalRequest)
      } catch (refreshErr: unknown) {
        drainQueue(refreshErr, null)
        forceLogout()
        return Promise.reject(refreshErr)
      } finally {
        isRefreshing = false
      }
    }

    return Promise.reject(buildApiError(error, errorCode))
  }
)

// ─── Helper nội bộ ────────────────────────────────────────────────────────

/**
 * Gắn userMessage tiếng Việt vào AxiosError để component UI hiển thị.
 */
function buildApiError(
  error: AxiosError<{ error?: { code?: string; message?: string } }>,
  errorCode: string | undefined
): ApiError {
  const fallbackMessage = error.response?.data.error?.message
  const userMessage = errorCode
    ? getErrorMessage(errorCode, fallbackMessage)
    : (fallbackMessage ?? 'Đã xảy ra lỗi. Vui lòng thử lại.')

  return Object.assign(error, { userMessage }) as ApiError
}
