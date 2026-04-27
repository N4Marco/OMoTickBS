/**
 * Interface cho dữ liệu phản hồi của rạp chiếu phim (Public API).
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
