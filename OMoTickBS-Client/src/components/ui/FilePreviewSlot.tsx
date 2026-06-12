import { useEffect } from 'react'
import { FileIcon, Trash2Icon } from 'lucide-react'
import { formatFileSize } from '@/utils/file.utils'
import type { SharedUploaderFile } from '../shared/DocumentUploader'
import { useFilePreview } from '@/hooks/use-file-preview'

export interface FilePreviewSlotProps {
  item: SharedUploaderFile
  index: number
  onRemove: (index: number, item: SharedUploaderFile) => void
  onPreview: (url: string, isPdf: boolean) => void
  showFileSize?: boolean
}

export default function FilePreviewSlot({
  item,
  index,
  onRemove,
  onPreview,
  showFileSize
}: FilePreviewSlotProps) {
  const { previewUrl, createPreview, setExternalUrl } = useFilePreview()

  useEffect(() => {
    if (item.file) {
      createPreview(item.file)
    } else {
      setExternalUrl(item.fileUrl || '')
    }
  }, [item.file, item.fileUrl, createPreview, setExternalUrl])

  if (!previewUrl && !item.file) return null

  const isPdf =
    previewUrl?.toLowerCase().endsWith('.pdf') ||
    item.fileType === 'PDF' ||
    item.file?.type === 'application/pdf'

  return (
    <div
      className='relative flex flex-col group rounded-sm border border-border p-1 bg-surface cursor-pointer hover:border-brand transition-colors'
      onClick={() => onPreview(previewUrl || '', Boolean(isPdf))}
    >
      <div className='relative w-full aspect-square overflow-hidden rounded-sm'>
        {isPdf ? (
          <div className='flex h-full w-full items-center justify-center bg-error-500/10'>
            <FileIcon className='h-8 w-8 text-error-500' />
          </div>
        ) : (
          <img
            src={previewUrl || ''}
            alt='preview file'
            className='h-full w-full object-cover'
          />
        )}
      </div>

      {showFileSize && item.file && (
        <div className='mt-1 flex items-center justify-center w-full'>
          <span className='text-[10px] font-medium text-text-muted bg-border/50 px-2 py-0.5 rounded-full truncate'>
            {formatFileSize(item.file.size)}
          </span>
        </div>
      )}
      <button
        type='button'
        onClick={(e) => {
          e.stopPropagation()
          onRemove(index, item)
        }}
        className='absolute -right-2 -top-2 rounded-full bg-surface border border-border p-1 text-text-subtle shadow hover:text-error-500 cursor-pointer z-10'
      >
        <Trash2Icon className='h-4 w-4' />
      </button>
    </div>
  )
}
