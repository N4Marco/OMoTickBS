import { useState, useCallback, useEffect, useRef } from 'react'

export function useFilePreview(initialUrl: string | null = null) {
  const [previewUrl, setPreviewUrl] = useState<string | null>(initialUrl)

  // Ref để lưu Object URL nội bộ
  const objectUrlRef = useRef<string | null>(null)

  // Hàm tạo preview từ File/Blob mới
  const createPreview = useCallback((file: File | Blob) => {
    // Xóa URL cũ nếu đã tồn tại (mở song song 2)
    if (objectUrlRef.current) {
      URL.revokeObjectURL(objectUrlRef.current)
    }

    const newUrl = URL.createObjectURL(file)
    objectUrlRef.current = newUrl
    setPreviewUrl(newUrl)

    return newUrl
  }, [])

  // Hàm xóa preview hiện tại
  const clearPreview = useCallback(() => {
    if (objectUrlRef.current) {
      URL.revokeObjectURL(objectUrlRef.current)
      objectUrlRef.current = null
    }
    setPreviewUrl(null)
  }, [])

  // Hàm set một URL bên ngoài (VD: URL từ API trả về, hoặc reset lại ban đầu)
  const setExternalUrl = useCallback((url: string | null) => {
    if (objectUrlRef.current) {
      URL.revokeObjectURL(objectUrlRef.current)
      objectUrlRef.current = null
    }
    setPreviewUrl(url)
  }, [])

  // Tự động dọn dẹp khi component bị unmount
  useEffect(() => {
    return () => {
      if (objectUrlRef.current) {
        URL.revokeObjectURL(objectUrlRef.current)
      }
    }
  }, [])

  return { previewUrl, createPreview, clearPreview, setExternalUrl }
}
