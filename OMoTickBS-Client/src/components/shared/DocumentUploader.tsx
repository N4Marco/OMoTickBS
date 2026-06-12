import { useRef } from 'react'
import { useMediaPreview } from '@/components/ui/MediaPreviewProvider'
import { Button } from 'antd'
import { UploadCloudIcon } from 'lucide-react'

export interface SharedUploaderFile {
  id?: string
  fileUrl: string
  fileType?: string
  file?: File
}

import FilePreviewSlot from '../ui/FilePreviewSlot'
interface DocumentUploaderProps {
  label: string
  hint: string
  files: SharedUploaderFile[]
  onAddFiles: (files: File[]) => void
  onRemoveFile: (index: number, file: SharedUploaderFile) => void
  error?: string
  onSave?: () => void
  isSaving?: boolean
  isSaveEnabled?: boolean
  saveLabel?: string
  maxFiles: number
  showFileSize?: boolean
}

export default function DocumentUploader({
  label,
  hint,
  files,
  onAddFiles,
  onRemoveFile,
  error,
  onSave,
  isSaving = false,
  isSaveEnabled = false,
  saveLabel = 'Lưu',
  maxFiles,
  showFileSize = true
}: DocumentUploaderProps) {
  const inputRef = useRef<HTMLInputElement>(null)
  const { showPreview } = useMediaPreview()

  // Pick 1 lượng <remainingSlot> trong multiple file người dùng chọn
  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const selectedFiles = Array.from(e.target.files || [])
    if (!selectedFiles.length) return
    if (inputRef.current) inputRef.current.value = ''

    const remainingSlots = maxFiles === 1 ? 1 : maxFiles - files.length
    if (remainingSlots <= 0) return

    const nextFiles = selectedFiles.slice(0, remainingSlots)
    onAddFiles(nextFiles)
  }

  const slots = Array.from({ length: maxFiles }).map((_, index) => {
    return files[index] || { type: 'empty' as const }
  })

  return (
    <div className='space-y-3'>
      <div className='flex items-center justify-between'>
        <div>
          <p className='mb-1 text-sm font-medium text-text'>{label}</p>
          <p className='text-xs text-text-muted'>{hint}</p>
        </div>
        {onSave && (
          <Button
            type={isSaveEnabled ? 'primary' : 'default'}
            onClick={onSave}
            loading={isSaving}
            disabled={!isSaveEnabled}
            icon={<UploadCloudIcon className='h-4 w-4' />}
            className='rounded-sm cursor-pointer'
          >
            {saveLabel}
          </Button>
        )}
      </div>

      <div className='bg-surface border border-border p-4 space-y-4 rounded-sm shadow-sm'>
        <div className='grid grid-cols-[repeat(auto-fill,minmax(100px,1fr))] gap-3'>
          {slots.map((slot, index) => {
            if ('type' in slot && slot.type === 'empty') {
              return (
                <div
                  key={`empty-${index}`}
                  className='flex aspect-square w-full cursor-pointer flex-col items-center justify-center rounded-sm border-2 border-dashed border-border transition-colors hover:border-brand hover:bg-surface'
                  onClick={() => inputRef.current?.click()}
                >
                  <UploadCloudIcon className='h-5 w-5 text-text-subtle mb-1' />
                  <span className='text-[10px] text-text-muted font-medium'>
                    Tải lên
                  </span>
                </div>
              )
            }

            const item = slot as SharedUploaderFile
            return (
              <FilePreviewSlot
                key={item.id ? `existing-${item.id}` : `new-${index}`}
                item={item}
                index={index}
                onRemove={onRemoveFile}
                onPreview={(url, isPdfFlag) => showPreview(url, isPdfFlag)}
                showFileSize={showFileSize}
              />
            )
          })}
        </div>
      </div>

      <input
        ref={inputRef}
        type='file'
        multiple={maxFiles !== 1}
        accept='image/jpeg,image/png,image/webp,application/pdf'
        className='hidden'
        onChange={handleFileChange}
        aria-label={`Chọn file ${label}`}
      />

      {error && <p className='text-sm text-error-500'>{error}</p>}
    </div>
  )
}
