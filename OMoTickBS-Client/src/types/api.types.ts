export interface ApiResponse<T> {
  success: boolean
  data: T | null
  errorCode?: string
  message?: string
}

export interface PaginatedResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  last: boolean
}
