import { parseApiError } from '@/lib/error-handler'
import { useState, useCallback } from 'react'

/**
 * Custom hook xử lý error nghiệp vụ trả về từ backend.
 */
export function useError() {
  const [error, setError] = useState<string | null>(null)

  const handleSetError = useCallback((err: unknown) => {
    const message = parseApiError(err)
    setError(message)
  }, [])

  const clearError = useCallback(() => setError(null), [])

  return { error, setError: handleSetError, clearError, rawError: error }
}
