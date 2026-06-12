import { Input } from 'antd'
import type { DocumentUploadItem } from '@/types/brand/brand.form'
import DocumentUploader, {
  type SharedUploaderFile
} from '@/components/shared/DocumentUploader'

interface CinemaKybDocumentUploaderProps {
  label: string
  hint: string
  field: {
    value: DocumentUploadItem | null
    onChange: (value: DocumentUploadItem | null) => void
    name?: string
    onBlur?: () => void
    ref?: React.Ref<unknown>
  }
  error?: string
  onSave?: () => void
  isSaving?: boolean
  maxFiles?: number
  isDirty?: boolean
  hasBackendDoc?: boolean
}

export default function CinemaKybDocumentUploader({
  label,
  hint,
  field,
  error,
  onSave,
  isSaving = false,
  maxFiles = Infinity,
  isDirty = false,
  hasBackendDoc = false
}: CinemaKybDocumentUploaderProps) {
  const value = field.value

  const activeExistingFiles =
    value?.existingFiles?.filter(
      (f) => !value.deletedFileIds?.includes(f.id)
    ) || []
  const newFiles = value?.files || []
  const currentTotal = activeExistingFiles.length + newFiles.length

  const files: SharedUploaderFile[] = [
    ...activeExistingFiles.map((f) => ({
      id: f.id,
      fileUrl: f.fileUrl,
      fileType: f.fileType
    })),
    ...newFiles.map((f) => ({
      file: f,
      fileUrl: ''
    }))
  ]

  const handleAddFiles = (nextFiles: File[]) => {
    const currentValue = value || {
      files: [],
      existingFiles: [],
      deletedFileIds: [],
      note: ''
    }

    const isReplace = maxFiles === 1

    const updatedFiles = isReplace
      ? nextFiles
      : [...(currentValue.files || []), ...nextFiles]
    const updatedDeletedFileIds =
      isReplace && currentValue.existingFiles
        ? currentValue.existingFiles.map((f) => f.id)
        : currentValue.deletedFileIds || []

    field.onChange({
      ...currentValue,
      files: updatedFiles,
      deletedFileIds: updatedDeletedFileIds
    })
  }

  // Hàm xử lý xóa file
  const handleRemoveFile = (index: number, item: SharedUploaderFile) => {
    if (!value) return

    if (item.id) {
      field.onChange({
        ...value,
        deletedFileIds: [...(value.deletedFileIds || []), item.id]
      })
    } else {
      const newFileIndex = index - activeExistingFiles.length
      field.onChange({
        ...value,
        files: (value.files || []).filter((_, i) => i !== newFileIndex)
      })
    }
  }

  // Hàm xử lý đổi file
  const handleFieldChange = (key: keyof DocumentUploadItem, val: string) => {
    const currentValue = value || {
      files: [],
      existingFiles: [],
      deletedFileIds: [],
      note: ''
    }
    field.onChange({
      ...currentValue,
      [key]: val
    })
  }

  // Cờ check save được chưa để bật nút lưu
  const isSaveEnabled = Boolean(
    value &&
    isDirty &&
    !isSaving &&
    (currentTotal > 0 || (hasBackendDoc && currentTotal === 0))
  )

  const saveLabel =
    !isDirty && hasBackendDoc
      ? 'Đã lưu'
      : currentTotal === 0 && hasBackendDoc
        ? 'Lưu xóa'
        : 'Lưu'

  return (
    <div className='space-y-4'>
      <DocumentUploader
        label={label}
        hint={hint}
        files={files}
        onAddFiles={handleAddFiles}
        onRemoveFile={handleRemoveFile}
        error={error}
        onSave={onSave}
        isSaving={isSaving}
        isSaveEnabled={isSaveEnabled}
        saveLabel={saveLabel}
        maxFiles={maxFiles}
      />

      <div className='bg-surface border border-border p-4 space-y-4 rounded-sm shadow-sm'>
        {/* Document metadata fields */}
        <div className='flex flex-col gap-4'>
          <div>
            <label className='block text-[11px] font-bold text-text-muted uppercase tracking-wider mb-1'>
              Số hiệu tài liệu / Đăng ký
            </label>
            <Input
              placeholder='Ví dụ: 0101234567...'
              value={value?.documentNumber || ''}
              onChange={(e) =>
                handleFieldChange('documentNumber', e.target.value)
              }
              className='rounded-sm'
            />
          </div>
          <div>
            <label className='block text-[11px] font-bold text-text-muted uppercase tracking-wider mb-1'>
              Người đại diện pháp luật
            </label>
            <Input
              placeholder='Họ và tên người đại diện...'
              value={value?.legalRepresentativeName || ''}
              onChange={(e) =>
                handleFieldChange('legalRepresentativeName', e.target.value)
              }
              className='rounded-sm'
            />
          </div>
          <div className='grid grid-cols-2 gap-10'>
            <div>
              <label className='block text-[11px] font-bold text-text-muted uppercase tracking-wider mb-1'>
                Ngày cấp
              </label>
              <Input
                type='date'
                value={value?.issueDate || ''}
                onChange={(e) => handleFieldChange('issueDate', e.target.value)}
                className='rounded-sm w-full'
              />
            </div>
            <div>
              <label className='block text-[11px] font-bold text-text-muted uppercase tracking-wider mb-1'>
                Ngày hết hạn
              </label>
              <Input
                type='date'
                value={value?.expiryDate || ''}
                onChange={(e) =>
                  handleFieldChange('expiryDate', e.target.value)
                }
                className='rounded-sm w-full'
              />
            </div>
          </div>
          <div>
            <label className='block text-[11px] font-bold text-text-muted uppercase tracking-wider mb-1'>
              Ghi chú cho đội ngũ kiểm duyệt
            </label>
            <Input
              placeholder='Ghi chú (không bắt buộc)'
              value={value?.note || ''}
              onChange={(e) => handleFieldChange('note', e.target.value)}
              className='rounded-sm'
            />
          </div>
        </div>
      </div>
    </div>
  )
}
