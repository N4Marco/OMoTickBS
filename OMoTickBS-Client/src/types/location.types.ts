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

/*
 * Kiểu dữ liệu cho vị trí địa lý.
 */
export type Location = {
  province: string
  subDivision: string
  lat: number
  lng: number
  isCurrentLocation?: boolean
}
