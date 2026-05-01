/**
 * Dữ liệu rạp chiếu phim công khai trả về từ backend.
 */
export interface PublicCinemaResponse {
  cinemaId: string
  name: string
  address: string
  provinceName: string
  lat: number
  longitude: number
  logo: string | null
}

/**
 * Tham số tọa độ để lấy danh sách rạp gần vị trí hiện tại.
 */
export interface GetPublicCinemasParams {
  lat: number
  lng: number
}
