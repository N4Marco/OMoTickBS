import type { ApiError } from '@/lib/error-handler'
import { useState, useCallback } from 'react'

/**
 * Custom hook xử lý error nghiệp vụ sau khi đã parse từ axios.
 */
export function useError() {
  const [error, setError] = useState<ApiError | null>(null)

  const handleSetError = useCallback((err: ApiError | null) => {
    setError(err)
  }, [])

  const clearError = useCallback(() => setError(null), [])

  return {
    error: error?.userMessage ?? null,
    rawError: error,
    setError: handleSetError,
    clearError
  }
}
