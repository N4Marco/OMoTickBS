import { apiClient } from '@/lib/axios'
import type { ApiResponse } from '@/types/shared/api.types'
import type {
  LocationResponse,
  ReverseGeocodeParams
} from '@/types/location.types'

/**
 * Lấy tên tỉnh/thành từ tọa độ hiện tại.
 * @param {ReverseGeocodeParams} params - Tọa độ cần reverse geocode.
 * @returns {Promise<LocationResponse>} Thông tin địa danh từ backend.
 */
export async function reverseGeocode({
  lat,
  lng
}: ReverseGeocodeParams): Promise<LocationResponse> {
  const response = await apiClient.get<ApiResponse<LocationResponse>>(
    '/locations/reverse-geocode',
    {
      params: { lat, lng }
    }
  )
  return response.data.data!
}
