import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { getManagerProfile, updateProfile } from '@/api/profile.api'
import { useError } from '@/hooks/use-error'
import { toast } from '@/lib/toast'
import type { UpdateProfileFormValues } from '@/schemas/user.schema'
import type {
  UpdateProfileRequest,
  UserProfileResponse,
  UserProfileManagerResponse
} from '@/types/user/user.dto'
import { QUERY_KEYS } from '@/constants/query-keys.constants'

export function useManagerProfile() {
  const queryClient = useQueryClient()
  const { handleError } = useError()

  const {
    data: profile,
    isLoading,
    error,
    refetch
  } = useQuery({
    queryKey: QUERY_KEYS.users.managerProfile,
    queryFn: getManagerProfile
  })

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
      queryClient.setQueryData<UserProfileManagerResponse>(
        QUERY_KEYS.users.managerProfile,
        (oldData) => {
          if (!oldData) return undefined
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

    updateProfileMutation.mutate(request)
  }

  return {
    profile,
    isLoading,
    error,
    refetch,
    handleUpdateProfile,
    isUpdatingProfile: updateProfileMutation.isPending
  }
}
