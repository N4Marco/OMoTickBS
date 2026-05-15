import {
  getErrorMessage,
  type ErrorCode
} from '@/constants/error-codes.constants'
import type { ApiError } from '@/lib/axios'

/**
 * Parse error của backend ra message đọc được.
 * @param err Error khi call api
 * @returns message theo ngôn ngữ người dùng chọn
 */
export const parseApiError = (err: unknown): string => {
  const apiErr = err as ApiError
  const code = apiErr?.response?.data?.error?.code as ErrorCode
  return getErrorMessage(code)
}
