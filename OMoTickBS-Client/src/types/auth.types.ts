/**
 * Vai trò người dùng trong hệ thống.
 * - MEMBER: Khách hàng thông thường
 * - TICKET_STAFF: Nhân viên bán vé / POS
 * - CINEMA_MANAGER: Quản lý rạp
 * - BRAND_ADMIN: Quản lý thương hiệu
 * - SUPER_ADMIN: Quản trị hệ thống
 */
export type UserRole =
  | 'MEMBER'
  | 'TICKET_STAFF'
  | 'CINEMA_MANAGER'
  | 'BRAND_ADMIN'
  | 'SUPER_ADMIN'

/**
 * Thông tin người dùng trả về từ API.
 */
export interface User {
  id: string
  email: string
  fullName: string
  phoneNumber?: string
  role: UserRole
  avatarUrl?: string
}

/**
 * Token xác thực trả về sau khi đăng nhập/làm mới.
 * Chỉ chứa accessToken (refreshToken lưu ở cookie HttpOnly).
 */
export interface AuthTokens {
  accessToken: string
}

/**
 * Dữ liệu gửi lên khi đăng nhập.
 */
export interface LoginRequest {
  email: string
  password: string
}

/**
 * Dữ liệu gửi lên khi đăng ký tài khoản.
 */
export interface RegisterRequest {
  email: string
  password: string
  fullName: string
  phoneNumber?: string
}

/**
 * Dữ liệu trả về sau khi đăng ký thành công.
 */
export interface RegisterResponseData {
  userId: string
  email: string
}

/**
 * Dữ liệu trả về sau khi đăng nhập thành công.
 */
export interface LoginResponseData {
  accessToken: string
  user: User
}

/**
 * Dữ liệu trả về khi làm mới access token.
 */
export interface RefreshResponseData {
  accessToken: string
}
