/**
 * Phản hồi thông tin hồ sơ cá nhân từ API.
 */
export interface UserProfileResponse {
  id: string
  email: string
  fullName: string
  phone: string | null
  avatarUrl: string | null
  createdAt: string
}

export interface UPDPermissionDto {
  code: string
  description: string
}

export interface UPDBrandDto {
  id: string
  name: string
  logoUrl: string | null
}

export interface UPDCinemaDto {
  id: string
  name: string
  logoUrl: string | null
}

export interface UPDRoleScopeDto {
  roleName: string
  roleDescription: string
  permissions: UPDPermissionDto[]
  brand: UPDBrandDto | null
  cinema: UPDCinemaDto | null
}

/**
 * Lấy hết thông tin user cho dashboard layout.
 */
export interface UserProfileManagerResponse extends UserProfileResponse {
  scopes: UPDRoleScopeDto[]
}

/**
 * Yêu cầu cập nhật hồ sơ cá nhân.
 */
export interface UpdateProfileRequest {
  fullName?: string
  phone?: string
  avatar?: File
  removeAvatar?: boolean
}
