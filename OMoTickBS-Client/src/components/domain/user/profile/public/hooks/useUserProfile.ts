import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { getProfile, updateProfile } from '@/api/profile.api'
import { useError } from '@/hooks/use-error'
import { toast } from '@/lib/toast'
import type { UpdateProfileFormValues } from '@/schemas/user.schema'
import type {
  UpdateProfileRequest,
  UserProfileResponse
} from '@/types/user/user.dto'
import { QUERY_KEYS } from '@/constants/query-keys.constants'
import { useEffect } from 'react'
import type { ApiError } from '@/lib/error-handler'

export function useUserProfile() {
  const queryClient = useQueryClient()
  const { handleError } = useError()

  const {
    data: profile,
    refetch,
    isLoading,
    error
  } = useQuery<UserProfileResponse, ApiError>({
    queryKey: QUERY_KEYS.users.profile,
    queryFn: getProfile
  })
  useEffect(() => {
    if (error) handleError(error)
  }, [error, handleError])

  const updateProfileMutation = useMutation({
    mutationFn: updateProfile,
    onSuccess: (updatedProfile) => {
      queryClient.setQueryData<UserProfileResponse>(
        QUERY_KEYS.users.profile,
        (oldData) => {
          if (!oldData) return updatedProfile
          return {
            ...oldData,
            ...updatedProfile
          }
        }
      )
      toast.success('Cập nhật thông tin thành công!')
    },
    onError: handleError
  })

  const handleUpdateProfile = (
    values: UpdateProfileFormValues,
    dirtyFields: Partial<Record<keyof UpdateProfileFormValues, boolean>>
  ) => {
    const request: UpdateProfileRequest = {}

    if (dirtyFields.fullName) {
      request.fullName = values.fullName
    }
    if (dirtyFields.phone) {
      request.phone = values.phone
    }
    if (dirtyFields.avatar) {
      request.avatar = values.avatar instanceof File ? values.avatar : undefined
    }
    if (dirtyFields.removeAvatar) {
      request.removeAvatar = values.removeAvatar
    }

    return updateProfileMutation.mutate(request)
  }

  return {
    profile,
    isLoading,
    refetch,
    handleUpdateProfile,
    isUpdatingProfile: updateProfileMutation.isPending
  }
}
