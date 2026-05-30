/**
 * Cấu trúc lỗi chuẩn trả về từ API.
 */
export interface ApiResponseError {
  code: string
}

/**
 * Envelope phản hồi chuẩn của backend.
 */
export interface ApiResponse<T> {
  success: boolean
  data: T | null
  error?: ApiResponseError
}
