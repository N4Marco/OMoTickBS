import { createContext, useContext, useState } from 'react'
import type { ReactNode } from 'react'
import { MediaPreviewer } from '@/components/ui/MediaPreviewer'

interface MediaPreviewContextType {
  showPreview: (url: string | null, isPdf?: boolean) => void
  closePreview: () => void
}

const MediaPreviewContext = createContext<MediaPreviewContextType | undefined>(
  undefined
)

export function useMediaPreview() {
  const context = useContext(MediaPreviewContext)
  if (!context) {
    throw new Error(
      'useMediaPreview must be used within a MediaPreviewProvider'
    )
  }
  return context
}

export function MediaPreviewProvider({ children }: { children: ReactNode }) {
  const [url, setUrl] = useState<string | null>(null)
  const [isPdf, setIsPdf] = useState<boolean | undefined>(undefined)

  const showPreview = (newUrl: string | null, pdfFlag?: boolean) => {
    setUrl(newUrl)
    setIsPdf(pdfFlag)
  }

  const closePreview = () => {
    setUrl(null)
    setIsPdf(undefined)
  }

  return (
    <MediaPreviewContext.Provider value={{ showPreview, closePreview }}>
      {children}
      <MediaPreviewer url={url} isPdf={isPdf} onClose={closePreview} />
    </MediaPreviewContext.Provider>
  )
}
