import { apiClient } from '@/lib/axios'
import type { ApiResponse } from '@/types/shared/api.types'
import type {
  UserProfileResponse,
  UpdateProfileRequest,
  UserProfileManagerResponse
} from '@/types/user/user.dto'

export async function getProfile(): Promise<UserProfileResponse> {
  const res =
    await apiClient.get<ApiResponse<UserProfileResponse>>('/users/profile')
  return res.data.data!
}

export async function getManagerProfile(): Promise<UserProfileManagerResponse> {
  const res = await apiClient.get<ApiResponse<UserProfileManagerResponse>>(
    '/manager/users/profile'
  )
  return res.data.data!
}

export async function updateProfile(
  data: UpdateProfileRequest
): Promise<UserProfileResponse> {
  const formData = new FormData()

  if (data.fullName !== undefined) {
    formData.append('fullName', data.fullName)
  }

  if (data.phone !== undefined && data.phone !== null) {
    formData.append('phone', data.phone)
  }

  if (data.avatar instanceof File) {
    formData.append('avatar', data.avatar)
  }

  if (data.removeAvatar !== undefined) {
    formData.append('removeAvatar', String(data.removeAvatar))
  }

  const res = await apiClient.patch<ApiResponse<UserProfileResponse>>(
    '/users/profile',
    formData
  )
  return res.data.data!
}
