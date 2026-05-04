import { apiClient } from '@/lib/axios'
import type { ApiResponse } from '@/types/api.types'
import type {
  GetPublicCinemasParams,
  PublicCinemaResponse
} from '@/types/cinema.types'

/**
 * Lấy danh sách rạp public theo tọa độ để backend xác định tỉnh thành.
 * @param {GetPublicCinemasParams} params - Tọa độ vị trí đang chọn.
 * @returns {Promise<ApiResponse<PublicCinemaResponse[]>>} Danh sách rạp phù hợp.
 */
export async function getPublicCinemas({
  lat,
  lng
}: GetPublicCinemasParams): Promise<ApiResponse<PublicCinemaResponse[]>> {
  return apiClient
    .get<ApiResponse<PublicCinemaResponse[]>>('/cinemas', {
      params: { lat, lng }
    })
    .then((response) => response.data)
}
