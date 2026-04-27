import { useRef, useState } from 'react'
import { Button, Input } from 'antd'
import { FileIcon, FileTextIcon, Trash2Icon } from 'lucide-react'
import { validateDocumentFile } from '@/schemas/brand.schema'
import type { DocumentUploadItem } from '@/types/brand.types'

interface Props {
  label: string
  hint: string
  value: DocumentUploadItem | null
  onChange: (item: DocumentUploadItem | null) => void
}

export default function DocumentUploader({
  label,
  hint,
  value,
  onChange
}: Props) {
  const [fileError, setFileError] = useState<string | null>(null)
  const inputRef = useRef<HTMLInputElement>(null)

  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0]
    if (!file) return

    const validationError = validateDocumentFile(file)
    if (validationError) {
      setFileError(validationError)
      return
    }

    setFileError(null)
    onChange({
      file,
      previewUrl: URL.createObjectURL(file),
      note: value?.note ?? ''
    })
  }

  const handleRemove = () => {
    onChange(null)
    setFileError(null)
    if (inputRef.current) inputRef.current.value = ''
  }

  const handleNoteChange = (note: string) => {
    if (!value) return
    onChange({ ...value, note })
  }

  // Nếu có file object, check type từ file. Nếu không, check đuôi từ previewUrl
  const isPdf = value?.file
    ? value.file.type === 'application/pdf'
    : value?.previewUrl.toLowerCase().endsWith('.pdf')

  return (
    <div className='space-y-3'>
      <div>
        <p className='mb-1 text-sm font-medium text-gray-700'>{label}</p>
        <p className='text-xs text-gray-400'>{hint}</p>
      </div>

      {!value ? (
        <div
          className='flex cursor-pointer flex-col items-center justify-center rounded-xl border-2 border-dashed border-gray-300 bg-gray-50 py-8 transition-colors hover:border-blue-400 hover:bg-blue-50'
          onClick={() => inputRef.current?.click()}
        >
          <FileTextIcon className='mb-2 h-10 w-10 text-gray-300' />
          <p className='text-sm font-medium text-gray-600'>Chọn file</p>
          <p className='mt-1 text-xs text-gray-400'>
            JPEG, PNG, WebP hoặc PDF — tối đa 10MB
          </p>
        </div>
      ) : (
        <div className='rounded-xl border border-gray-200 bg-white p-4'>
          <div className='flex items-start gap-4'>
            {isPdf ? (
              <div className='flex h-16 w-16 shrink-0 items-center justify-center rounded-lg bg-red-50'>
                <FileIcon className='h-8 w-8 text-red-400' />
              </div>
            ) : (
              <img
                src={value.previewUrl}
                alt='preview'
                className='h-16 w-16 shrink-0 rounded-lg object-cover'
              />
            )}

            <div className='min-w-0 flex-1'>
              <p className='truncate text-sm font-medium text-gray-800'>
                {value.file ? value.file.name : 'Tài liệu đã tải lên'}
              </p>
              <p className='mt-0.5 text-xs text-gray-400'>
                {value.file
                  ? `${(value.file.size / 1024 / 1024).toFixed(2)} MB`
                  : 'Sẵn sàng'}
              </p>

              <div className='mt-2'>
                <Input
                  placeholder='Ghi chú (không bắt buộc)'
                  size='small'
                  value={value.note}
                  onChange={(e) => handleNoteChange(e.target.value)}
                />
              </div>
            </div>

            <button
              type='button'
              onClick={handleRemove}
              className='shrink-0 text-gray-400 hover:text-red-500'
              aria-label='Xóa file'
            >
              <Trash2Icon className='h-4 w-4' />
            </button>
          </div>
        </div>
      )}

      <input
        ref={inputRef}
        type='file'
        accept='image/jpeg,image/png,image/webp,application/pdf'
        className='hidden'
        onChange={handleFileChange}
        aria-label={`Chọn file ${label}`}
      />

      {fileError && <p className='text-sm text-red-500'>{fileError}</p>}

      {!value && (
        <Button
          size='small'
          onClick={() => inputRef.current?.click()}
          className='w-full'
        >
          Chọn file
        </Button>
      )}
    </div>
  )
}
