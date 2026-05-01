import { useRef, useState } from 'react'
import { Button, Input } from 'antd'
import {
  FileIcon,
  FileTextIcon,
  Trash2Icon,
  UploadCloudIcon
} from 'lucide-react'
import { validateDocumentFile } from '@/schemas/brand.schema'
import type { DocumentUploadItem } from '@/types/brand.types'

interface Props {
  label: string
  hint: string
  value: DocumentUploadItem | null
  onChange: (item: DocumentUploadItem | null) => void
  onSave: (item: DocumentUploadItem) => Promise<DocumentUploadItem | null>
  maxFiles: number
}

export default function DocumentUploader({
  label,
  hint,
  value,
  onChange,
  onSave,
  maxFiles
}: Props) {
  const [fileError, setFileError] = useState<string | null>(null)
  const [isSaving, setIsSaving] = useState(false)
  const inputRef = useRef<HTMLInputElement>(null)

  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const files = Array.from(e.target.files || [])
    if (!files.length) return

    let currentError: string | null = null
    for (const file of files) {
      const err = validateDocumentFile(file)
      if (err) {
        currentError = err
        break
      }
    }

    if (currentError) {
      setFileError(currentError)
      return
    }

    setFileError(null)

    const nextFiles = maxFiles === 1 ? files.slice(-1) : files
    const currentPreviewCount = value?.previewUrls.length ?? 0

    if (maxFiles > 1 && currentPreviewCount + nextFiles.length > maxFiles) {
      setFileError(
        `Chỉ được lưu tối đa ${maxFiles} file cho loại tài liệu này.`
      )
      return
    }

    const shouldReplace = maxFiles === 1
    const newFiles = shouldReplace
      ? nextFiles
      : [...(value?.files || []), ...nextFiles]
    const newObjectUrls = nextFiles.map((f) => URL.createObjectURL(f))
    const newPreviewUrls = shouldReplace
      ? newObjectUrls
      : [...(value?.previewUrls || []), ...newObjectUrls]

    onChange({
      files: newFiles,
      previewUrls: newPreviewUrls,
      existingFileUrls: shouldReplace ? [] : (value?.existingFileUrls ?? []),
      note: value?.note ?? '',
      isSaved: false,
      hasPersistedDocument: value?.hasPersistedDocument ?? false
    })

    if (inputRef.current) inputRef.current.value = ''
  }

  const handleRemove = (indexToRemove: number) => {
    if (!value) return

    const existingCount = value.existingFileUrls.length
    const isExistingFile = indexToRemove < existingCount
    const fileIndexToRemove = indexToRemove - existingCount
    const removedPreviewUrl = value.previewUrls[indexToRemove]

    const newExistingFileUrls = isExistingFile
      ? value.existingFileUrls.filter((_, i) => i !== indexToRemove)
      : value.existingFileUrls
    const newFiles = isExistingFile
      ? value.files
      : value.files.filter((_, i) => i !== fileIndexToRemove)
    const newPreviewUrls = value.previewUrls.filter(
      (_, i) => i !== indexToRemove
    )

    if (!isExistingFile && removedPreviewUrl?.startsWith('blob:')) {
      URL.revokeObjectURL(removedPreviewUrl)
    }

    if (newPreviewUrls.length === 0) {
      onChange(
        value.hasPersistedDocument
          ? {
              files: [],
              previewUrls: [],
              existingFileUrls: [],
              note: '',
              isSaved: false,
              hasPersistedDocument: true
            }
          : null
      )
    } else {
      onChange({
        ...value,
        files: newFiles,
        existingFileUrls: newExistingFileUrls,
        previewUrls: newPreviewUrls,
        isSaved: false
      })
    }
  }

  const handleNoteChange = (note: string) => {
    if (!value) return
    onChange({ ...value, note, isSaved: false })
  }

  const handleSaveClick = async () => {
    if (!value) return
    setIsSaving(true)
    try {
      const savedItem = await onSave(value)
      onChange(savedItem)
    } catch (error) {
      console.error(error)
      setFileError('Lỗi khi lưu tài liệu.')
    } finally {
      setIsSaving(false)
    }
  }

  return (
    <div className='space-y-3'>
      <div className='flex items-center justify-between'>
        <div>
          <p className='mb-1 text-sm font-medium text-gray-700'>{label}</p>
          <p className='text-xs text-gray-400'>{hint}</p>
        </div>
        {value &&
          (value.previewUrls.length > 0 || value.hasPersistedDocument) && (
            <Button
              type={value.isSaved ? 'default' : 'primary'}
              onClick={handleSaveClick}
              loading={isSaving}
              disabled={value.isSaved || isSaving}
              icon={<UploadCloudIcon className='h-4 w-4' />}
            >
              {value.isSaved
                ? 'Đã lưu'
                : value.previewUrls.length === 0
                  ? 'Lưu xóa'
                  : 'Lưu'}
            </Button>
          )}
      </div>

      {!value || value.previewUrls.length === 0 ? (
        <div
          className='flex cursor-pointer flex-col items-center justify-center rounded-xl border-2 border-dashed border-gray-300 bg-gray-50 py-8 transition-colors hover:border-blue-400 hover:bg-blue-50'
          onClick={() => inputRef.current?.click()}
        >
          <FileTextIcon className='mb-2 h-10 w-10 text-gray-300' />
          <p className='text-sm font-medium text-gray-600'>Chọn file</p>
          <p className='mt-1 text-xs text-gray-400'>
            Có thể chọn nhiều trang (JPEG, PNG, WebP hoặc PDF)
          </p>
        </div>
      ) : (
        <div className='rounded-xl border border-gray-200 bg-white p-4 space-y-4'>
          <div className='grid grid-cols-2 gap-3 sm:grid-cols-4'>
            {value.previewUrls.map((url, index) => {
              const fileIndex = index - value.existingFileUrls.length
              const isPdf =
                url.toLowerCase().endsWith('.pdf') ||
                value.files[fileIndex]?.type === 'application/pdf'
              return (
                <div
                  key={index}
                  className='relative group rounded-lg border border-gray-200 p-1'
                >
                  {isPdf ? (
                    <div className='flex h-24 w-full items-center justify-center rounded bg-red-50'>
                      <FileIcon className='h-8 w-8 text-red-400' />
                    </div>
                  ) : (
                    <img
                      src={url}
                      alt={`preview ${index}`}
                      className='h-24 w-full rounded object-cover'
                    />
                  )}
                  <button
                    type='button'
                    onClick={() => handleRemove(index)}
                    className='absolute -right-2 -top-2 rounded-full bg-white p-1 text-gray-400 shadow hover:text-red-500'
                  >
                    <Trash2Icon className='h-4 w-4' />
                  </button>
                </div>
              )
            })}
            <div
              className='flex h-24 w-full cursor-pointer flex-col items-center justify-center rounded-lg border-2 border-dashed border-gray-300 bg-gray-50 transition-colors hover:border-blue-400 hover:bg-blue-50'
              onClick={() => inputRef.current?.click()}
            >
              <span className='text-xl text-gray-400'>+</span>
            </div>
          </div>

          <div className='mt-4'>
            <Input
              placeholder='Ghi chú (không bắt buộc)'
              value={value.note}
              onChange={(e) => handleNoteChange(e.target.value)}
            />
          </div>
        </div>
      )}

      <input
        ref={inputRef}
        type='file'
        multiple
        accept='image/jpeg,image/png,image/webp,application/pdf'
        className='hidden'
        onChange={handleFileChange}
        aria-label={`Chọn file ${label}`}
      />

      {fileError && <p className='text-sm text-red-500'>{fileError}</p>}
    </div>
  )
}
