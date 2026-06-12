import { createPortal } from 'react-dom'
import { X } from 'lucide-react'

export interface MediaPreviewerProps {
  url: string | null
  isPdf?: boolean
  onClose: () => void
}

export function MediaPreviewer({ url, isPdf, onClose }: MediaPreviewerProps) {
  if (!url) return null

  const renderAsPdf = isPdf ?? url.toLowerCase().includes('.pdf')

  return createPortal(
    <div
      className='fixed inset-0 z-9999 flex items-center justify-center bg-black/50 backdrop-blur-md'
      onClick={onClose}
    >
      <button
        type='button'
        onClick={onClose}
        className='cursor-pointer absolute top-6 right-6 text-white hover:text-slate-300 bg-black/40 hover:bg-black/60 rounded-full p-2 transition-colors z-10000 border-none'
        aria-label='Đóng'
      >
        <X className='h-6 w-6' />
      </button>
      <div
        className='relative flex h-[88vh] w-[90vw] items-center justify-center transition-transform duration-200 ease-out'
        onClick={(e) => e.stopPropagation()}
      >
        {renderAsPdf ? (
          <iframe
            src={url}
            className='w-full h-full bg-white rounded-sm border-none'
            title='Document PDF'
          />
        ) : (
          <img
            src={url}
            alt='preview'
            className='max-h-full max-w-full object-contain shadow-2xl rounded-sm'
          />
        )}
      </div>
    </div>,
    document.body
  )
}
