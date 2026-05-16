import { useMutation } from '@tanstack/react-query'
import { reverseGeocode } from '@/api/location.api'
import { useError } from '@/hooks/use-error'
import type { Location } from '@/types/location.types'

type Props = {
  setLocation: (loc: Location) => void
  onCompleted?: () => void
}

export function useReverseGeocode({ setLocation, onCompleted }: Props) {
  const { error: serverError, setError, clearError } = useError()

  const getCoordinates = (): Promise<GeolocationPosition> => {
    return new Promise((resolve, reject) => {
      if (!navigator.geolocation) {
        reject(new Error())
        return
      }
      navigator.geolocation.getCurrentPosition(resolve, reject, {
        enableHighAccuracy: true,
        timeout: 5000
      })
    })
  }

  const mutation = useMutation({
    mutationFn: reverseGeocode
  })

  const handleUseCurrentLocation = async () => {
    clearError()

    try {
      const position = await getCoordinates()
      const { latitude: lat, longitude: lng } = position.coords

      const response = await mutation.mutateAsync({ lat, lng })

      setLocation({
        province: response.province,
        subDivision: 'Vị trí hiện tại',
        lat,
        lng
      })
      onCompleted?.()
    } catch (error: unknown) {
      // Chỉ set Error nếu không phải do user chủ động cancel/deny
      // 1 là PERMISSION_DENIED
      if (error instanceof Error && (error as { code?: number }).code !== 1) {
        setError(error)
      }
      onCompleted?.()
    }
  }

  return {
    serverError,
    isLoadingLocation: mutation.isPending,
    handleUseCurrentLocation
  }
}
