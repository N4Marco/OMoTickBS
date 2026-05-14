import { useMutation } from '@tanstack/react-query'
import { message } from 'antd'
import { reverseGeocode } from '@/api/location.api'
import { DEFAULT_LOCATION } from '@/constants/provinces.constants'

type UseReverseGeocodeParams = {
  setLocation: (
    province: string,
    subDivision: string,
    lat?: number,
    lng?: number
  ) => void
  onCompleted?: () => void
}

export function useReverseGeocode({
  setLocation,
  onCompleted
}: UseReverseGeocodeParams) {
  const mutation = useMutation({
    mutationFn: ({ lat, lng }: { lat: number; lng: number }) =>
      reverseGeocode({ lat, lng })
  })

  const handleUseCurrentLocation = () => {
    if (!navigator.geolocation) {
      setLocation(
        DEFAULT_LOCATION.name,
        DEFAULT_LOCATION.subDivision,
        DEFAULT_LOCATION.lat,
        DEFAULT_LOCATION.lng
      )
      onCompleted?.()
      return
    }

    navigator.geolocation.getCurrentPosition(
      async (position) => {
        const lat = position.coords.latitude
        const lng = position.coords.longitude

        try {
          const response = await mutation.mutateAsync({ lat, lng })
          const province = response.data?.province ?? 'Vị trí hiện tại'
          setLocation(province, 'Vị trí hiện tại', lat, lng)
          onCompleted?.()
        } catch (error) {
          message.error('Lỗi kết nối. Không thể xác định vị trí hiện tại.')
        }
      },
      () => {
        setLocation(
          DEFAULT_LOCATION.name,
          DEFAULT_LOCATION.subDivision,
          DEFAULT_LOCATION.lat,
          DEFAULT_LOCATION.lng
        )
        onCompleted?.()
      }
    )
  }

  return {
    isLoadingLocation: mutation.isPending,
    handleUseCurrentLocation
  }
}
