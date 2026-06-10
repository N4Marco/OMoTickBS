import { getErrorMessage as getErrorMessageByCode } from '@/constants/error-codes.constants'
import type { ApiResponse } from '@/types/shared/api.types'
import { AxiosError, isAxiosError } from 'axios'

/**
 * HTTP status, error code được coi là lỗi hệ thống.
 */
export const SYSTEM_ERROR_HTTP = new Set([429, 500, 502, 503, 504])
export const SYSTEM_ERROR_CODES = new Set([
  'ERR_CONNECTION_REFUSED',
  'ERR_TOO_MANY_REQUESTS',
  'ERR_BAD_GATEWAY',
  'ERR_SERVICE_UNAVAILABLE'
])

/**
 * Lỗi API kế thừa từ AxiosError với các field bổ sung cho UI.
 *
 * - `errorCode`  — error code từ response body (ERR_FORBIDDEN, ERR_NOT_FOUND...)
 * - `httpStatus` — HTTP status code (401, 404, 500...)
 * - `userMessage` — message tiếng Việt, CHỈ có giá trị nếu là system error.
 *                   Business error để hook tự lấy qua getErrorMessage(err.errorCode).
 */
export interface ApiError extends AxiosError<ApiResponse<null>> {
  errorCode: string | undefined
  httpStatus: number | undefined
  userMessage: string | undefined
}

/**
 * Bọc mọi error thành ApiError chuẩn mà không mutate object gốc.
 */
// Dùng Object.create để giữ nguyên prototype chain của AxiosError
// (isAxiosError, instanceof AxiosError tiếp tục hoạt động đúng).
export function buildApiError(error: unknown): ApiError {
  if (isAxiosError<ApiResponse<null>>(error)) {
    const errorCode = error.response
      ? error.response.data?.error?.code
      : 'ERR_CONNECTION_REFUSED'
    const httpStatus = error.response?.status

    const isSystemError =
      !error.response ||
      (httpStatus !== undefined && SYSTEM_ERROR_HTTP.has(httpStatus)) ||
      (errorCode !== undefined && SYSTEM_ERROR_CODES.has(errorCode))

    // userMessage chỉ dành cho system error — business error để hook lo
    const userMessage = isSystemError
      ? getErrorMessageByCode(errorCode || '')
      : undefined

    return Object.create(error, {
      errorCode: {
        value: errorCode,
        enumerable: true,
        writable: true,
        configurable: true
      },
      httpStatus: {
        value: httpStatus,
        enumerable: true,
        writable: true,
        configurable: true
      },
      userMessage: {
        value: userMessage,
        enumerable: true,
        writable: true,
        configurable: true
      }
    }) as ApiError
  }

  // Lỗi ngoài Axios (Runtime JS, CORS...) — luôn là system error
  const genericError = error instanceof Error ? error : new Error(String(error))

  return Object.create(genericError, {
    errorCode: {
      value: undefined,
      enumerable: true,
      writable: true,
      configurable: true
    },
    httpStatus: {
      value: undefined,
      enumerable: true,
      writable: true,
      configurable: true
    },
    userMessage: {
      value: 'Lỗi hệ thống hoặc mất kết nối mạng. Vui lòng thử lại sau.',
      enumerable: true,
      writable: true,
      configurable: true
    }
  }) as ApiError
}

// ─── Type guard ───────────────────────────────────────────────────────────────

/**
 * Kiểm tra một error có phải là ApiError không.
 */
export function isApiError(error: unknown): error is ApiError {
  return (
    error !== null &&
    typeof error === 'object' &&
    'errorCode' in error &&
    'httpStatus' in error &&
    'userMessage' in error
  )
}
