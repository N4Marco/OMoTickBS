import { apiClient } from '@/lib/axios'
import type { ApiResponse } from '@/types/shared/api.types'
import type {
  LoginRequest,
  RegisterRequest,
  RegisterResponse,
  AuthTokenResponse
} from '@/types/auth/auth.dto'

/**
 * Đăng ký tài khoản thành viên mới.
 * @param {RegisterRequest} data - Thông tin đăng ký của người dùng.
 * @returns {Promise<RegisterResponse>} Dữ liệu người dùng vừa được tạo.
 */
export async function register(
  data: RegisterRequest
): Promise<RegisterResponse> {
  const response = await apiClient.post<ApiResponse<RegisterResponse>>(
    '/auth/register',
    data
  )
  return response.data.data!
}

/**
 * Đăng nhập, nhận access token và thông tin người dùng.
 * Refresh token sẽ được backend tự động set vào cookie HttpOnly.
 * @param {LoginRequest} data - Thông tin đăng nhập của người dùng.
 * @returns {Promise<AuthTokenResponse>} Access token và thông tin người dùng.
 */
export async function login(data: LoginRequest): Promise<AuthTokenResponse> {
  const response = await apiClient.post<ApiResponse<AuthTokenResponse>>(
    '/auth/login',
    data
  )
  return response.data.data!
}

/**
 * Làm mới access token. Refresh token sẽ tự động gửi qua cookie (withCredentials=true).
 * @returns {Promise<AuthTokenResponse>} Access token mới (user = null).
 */
export async function refreshToken(): Promise<AuthTokenResponse> {
  const response =
    await apiClient.post<ApiResponse<AuthTokenResponse>>('/auth/refresh')
  return response.data.data!
}

/**
 * Đăng xuất, server blacklist access token và xóa refresh cookie.
 * @returns {Promise<void>} Không trả dữ liệu.
 */
export async function logout(): Promise<void> {
  await apiClient.post('/auth/logout')
}
