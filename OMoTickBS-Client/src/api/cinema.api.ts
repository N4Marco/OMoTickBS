import { apiClient } from '@/lib/axios'
import type { ApiResponse } from '@/types/api.types'
import type { PublicCinemaResponse } from '@/types/cinema.types'

/**
 * Lấy danh sách rạp public theo tọa độ để backend xác định tỉnh thành.
 * @param lat Vĩ độ của vị trí đang chọn
 * @param lng Kinh độ của vị trí đang chọn
 */
export function getPublicCinemas(lat: number, lng: number) {
  return apiClient.get<ApiResponse<PublicCinemaResponse[]>>('/cinemas', {
    params: { lat, lng }
  })
}
