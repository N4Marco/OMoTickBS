import { getErrorMessage } from '@/constants/error-codes.constants'
import type { ApiResponse } from '@/types/api.types'
import { AxiosError, isAxiosError } from 'axios'

/**
 * Lỗi API kế thừa từ AxiosError (với body là ApiResponse)
 * và được gắn thêm thông điệp tiếng Việt (userMessage) cho UI.
 */
export interface ApiError extends AxiosError<ApiResponse<null>> {
  userMessage: string
}

/**
 * Xử lý và ép kiểu mọi lỗi văng ra thành ApiError chuẩn.
 * Nhận `unknown` để an toàn bọc cả lỗi nội bộ (như lúc catch refresh token).
 */
export function buildApiError(error: unknown): ApiError {
  // Nếu là lỗi sinh ra từ Axios
  if (isAxiosError<ApiResponse<null>>(error)) {
    // TypeScript sẽ tự hiểu data có kiểu ApiResponse<null>
    const errorCode = error.response?.data?.error?.code

    const userMessage = errorCode
      ? getErrorMessage(errorCode)
      : 'Đã có lỗi xảy ra. Vui lòng thử lại.'

    return Object.assign(error, { userMessage }) as ApiError
  }

  // Nếu là lỗi ngoài Axios (Ví dụ: Runtime JS error, hoặc fetch bị chặn do CORS/trình duyệt)
  const genericError = error instanceof Error ? error : new Error(String(error))

  return Object.assign(genericError, {
    userMessage: 'Lỗi hệ thống hoặc mất kết nối mạng. Vui lòng thử lại sau.'
  }) as ApiError
}
