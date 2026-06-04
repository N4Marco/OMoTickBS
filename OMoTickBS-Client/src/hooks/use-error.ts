import { useCallback } from 'react'
import { getErrorMessage } from '@/constants/error-codes.constants'
import type { ApiError } from '@/lib/error-handler'
import { toast } from '@/lib/toast'

export function useError() {
  const handleError = useCallback((err: ApiError | null) => {
    if (!err) return
    // Nếu là system error (có userMessage), axios interceptor đã hiển thị toast rồi -> bỏ qua
    if (err.userMessage !== undefined) return

    const errMsg = getErrorMessage(err.errorCode || '') || 'Đã có lỗi xảy ra.'
    toast.error(errMsg)
  }, [])

  return {
    handleError
  }
}
