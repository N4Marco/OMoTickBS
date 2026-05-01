/**
 * Cấu trúc lỗi chuẩn trả về từ API.
 */
export interface ApiResponseError {
  code: string
  message: string
}

/**
 * Envelope phản hồi chuẩn của backend.
 */
export interface ApiResponse<T> {
  success: boolean
  data: T | null
  error?: ApiResponseError
}

/**
 * Cấu trúc dữ liệu phân trang dùng chung.
 */
export interface PaginatedResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  last: boolean
}
