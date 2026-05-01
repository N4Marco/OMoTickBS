import { apiClient } from '@/lib/axios'
import type { ApiResponse } from '@/types/api.types'
import type {
  LoginRequest,
  LoginResponseData,
  RefreshResponseData,
  RegisterRequest,
  RegisterResponseData
} from '@/types/auth.types'

/**
 * Đăng ký tài khoản thành viên mới.
 * @param {RegisterRequest} data - Thông tin đăng ký của người dùng.
 * @returns {Promise<RegisterResponseData>} Dữ liệu người dùng vừa được tạo.
 */
export async function register(
  data: RegisterRequest
): Promise<RegisterResponseData> {
  const response = await apiClient.post<ApiResponse<RegisterResponseData>>(
    '/auth/register',
    data
  )
  return response.data.data!
}

/**
 * Đăng nhập, nhận access token và thông tin người dùng.
 * Refresh token sẽ được backend tự động set vào cookie HttpOnly.
 * @param {LoginRequest} data - Thông tin đăng nhập của người dùng.
 * @returns {Promise<LoginResponseData>} Access token và thông tin người dùng.
 */
export async function login(data: LoginRequest): Promise<LoginResponseData> {
  const response = await apiClient.post<ApiResponse<LoginResponseData>>(
    '/auth/login',
    data
  )
  return response.data.data!
}

/**
 * Làm mới access token. Refresh token sẽ tự động gửi qua cookie (withCredentials=true).
 * @returns {Promise<RefreshResponseData>} Access token mới.
 */
export async function refreshToken(): Promise<RefreshResponseData> {
  const response =
    await apiClient.post<ApiResponse<RefreshResponseData>>('/auth/refresh')
  return response.data.data!
}

/**
 * Đăng xuất, server blacklist access token và xóa refresh cookie.
 * @returns {Promise<void>} Không trả dữ liệu.
 */
export async function logout(): Promise<void> {
  await apiClient.post('/auth/logout')
}
