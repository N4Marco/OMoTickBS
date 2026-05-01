/**
 * Kết quả reverse geocode theo tọa độ.
 */
export interface LocationResponse {
  province: string
}

/**
 * Tham số tọa độ dùng cho reverse geocode.
 */
export interface ReverseGeocodeParams {
  lat: number
  lng: number
}
