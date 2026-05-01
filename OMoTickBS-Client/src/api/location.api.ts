import { apiClient } from '@/lib/axios'
import type { ApiResponse } from '@/types/api.types'
import type {
  LocationResponse,
  ReverseGeocodeParams
} from '@/types/location.types'

/**
 * Lấy tên tỉnh/thành từ tọa độ hiện tại.
 * @param {ReverseGeocodeParams} params - Tọa độ cần reverse geocode.
 * @returns {Promise<ApiResponse<LocationResponse>>} Thông tin địa danh từ backend.
 */
export async function reverseGeocode({
  lat,
  lng
}: ReverseGeocodeParams): Promise<ApiResponse<LocationResponse>> {
  const response = await apiClient.get<ApiResponse<LocationResponse>>(
    '/locations/reverse-geocode',
    {
      params: { lat, lng }
    }
  )
  return response.data
}
