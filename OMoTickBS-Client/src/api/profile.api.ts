import { apiClient } from '@/lib/axios'
import type { ApiResponse } from '@/types/shared/api.types'
import type {
  UserProfileResponse,
  UpdateProfileRequest
} from '@/types/user/user.dto'

export async function getProfile(): Promise<UserProfileResponse> {
  const res =
    await apiClient.get<ApiResponse<UserProfileResponse>>('/users/profile')
  return res.data.data!
}

export async function updateProfile(
  data: UpdateProfileRequest
): Promise<UserProfileResponse> {
  const formData = new FormData()

  if (data.fullName !== undefined) {
    formData.append('fullName', data.fullName)
  }

  if (data.phone !== undefined) {
    formData.append('phone', data.phone ?? '')
  }

  if (data.avatar) {
    formData.append('avatar', data.avatar)
  }

  const res = await apiClient.patch<ApiResponse<UserProfileResponse>>(
    '/users/profile',
    formData
  )
  return res.data.data!
}
