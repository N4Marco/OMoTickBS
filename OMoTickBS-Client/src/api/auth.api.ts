import { apiClient } from '@/lib/axios'
import type { ApiResponse } from '@/types/api.types'
import type { LoginRequest, RegisterRequest } from '@/types/auth.types'
import type { User } from '@/types/auth.types'

interface RegisterResponseData {
  userId: string
  email: string
}

interface LoginResponseData {
  accessToken: string
  user: User
}

interface RefreshResponseData {
  accessToken: string
}

/**
 * Đăng ký tài khoản thành viên mới.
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
 */
export async function refreshToken(): Promise<RefreshResponseData> {
  const response =
    await apiClient.post<ApiResponse<RefreshResponseData>>('/auth/refresh')
  return response.data.data!
}

/**
 * Đăng xuất, server blacklist access token và xóa refresh cookie.
 */
export async function logout(): Promise<void> {
  await apiClient.post('/auth/logout')
}
