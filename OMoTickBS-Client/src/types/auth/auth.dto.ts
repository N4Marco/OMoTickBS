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
 * DTO thông tin người dùng trả về sau khi đăng nhập.
 */
export interface UserDto {
  id: string
  email: string
  fullName: string
  phoneNumber?: string
  role: UserRole
  avatarUrl?: string
}

/**
 * Payload gửi lên khi đăng nhập.
 */
export interface LoginRequest {
  email: string
  password: string
}

/**
 * Payload gửi lên khi đăng ký tài khoản.
 */
export interface RegisterRequest {
  fullName: string
  email: string
  phoneNumber?: string
  password: string
}

/**
 * Dữ liệu trả về sau khi đăng ký thành công.
 */
export interface RegisterResponse {
  userId: string
  email: string
}

/**
 * Dữ liệu trả về sau khi đăng nhập hoặc làm mới token.
 */
export interface AuthTokenResponse {
  accessToken: string
  user: UserDto | null
}
