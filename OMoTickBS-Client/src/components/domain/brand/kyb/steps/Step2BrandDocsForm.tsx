import { useState } from 'react'
import { Controller, useForm, useFormState } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import type {
  DocumentUploadItem,
  AllDocumentsFormValues
} from '@/types/brand/brand.form'
import type { BrandDocumentType, BODocumentDto } from '@/types/brand/brand.dto'
import { brandDocumentsSchema } from '@/schemas/brand.schema'
import KybDocumentUploader from '../KybDocumentUploader'

type FieldName = 'businessLicense' | 'filmLicense' | 'trademarkCertificate'
const DOC_CONFIGS = [
  {
    key: 'businessLicense' as FieldName,
    docType: 'BUSINESS_REGISTRATION_CERTIFICATE' as BrandDocumentType,
    shortLabel: 'Đăng ký Doanh nghiệp *',
    fullLabel: 'Giấy chứng nhận đăng ký doanh nghiệp *',
    hint: 'Do Phòng đăng ký kinh doanh cấp',
    maxFiles: 2
  },
  {
    key: 'filmLicense' as FieldName,
    docType: 'FILM_SCREENING_LICENSE' as BrandDocumentType,
    shortLabel: 'Giấy phép Phổ biến Phim *',
    fullLabel: 'Giấy phép phổ biến phim *',
    hint: 'Do Cục Điện ảnh cấp',
    maxFiles: 1
  },
  {
    key: 'trademarkCertificate' as FieldName,
    docType: 'TRADEMARK_CERTIFICATE' as BrandDocumentType,
    shortLabel: 'Giấy phép Nhãn hiệu *',
    fullLabel: 'Giấy chứng nhận đăng ký nhãn hiệu *',
    hint: 'Do Cục Sở hữu trí tuệ cấp',
    maxFiles: 1
  }
]

interface Step2BrandDocsFormProps {
  documents: BODocumentDto[]
  onSaveDocument: (
    fileType: BrandDocumentType,
    item: DocumentUploadItem
  ) => Promise<DocumentUploadItem | null>
  isSavingDoc: boolean
}

export function Step2BrandDocsForm({
  documents,
  onSaveDocument,
  isSavingDoc
}: Step2BrandDocsFormProps) {
  const getDocItem = (docType: BrandDocumentType): DocumentUploadItem => {
    const doc = documents.find((d) => d.documentType === docType)
    return {
      files: [],
      existingFiles: doc?.medias ?? [],
      deletedFileIds: [],
      note: doc?.documentNote ?? '',
      documentNumber: doc?.documentNumber ?? '',
      legalRepresentativeName: doc?.legalRepresentativeName ?? '',
      issueDate: doc?.issueDate ?? '',
      expiryDate: doc?.expiryDate ?? ''
    }
  }

  const { control, getValues, resetField } = useForm<AllDocumentsFormValues>({
    resolver: zodResolver(brandDocumentsSchema),
    values: {
      businessLicense: getDocItem('BUSINESS_REGISTRATION_CERTIFICATE'),
      filmLicense: getDocItem('FILM_SCREENING_LICENSE'),
      trademarkCertificate: getDocItem('TRADEMARK_CERTIFICATE')
    },
    resetOptions: {
      keepDirtyValues: true
    }
  })

  const { dirtyFields } = useFormState({ control })

  const [activeTab, setActiveTab] = useState<FieldName>('businessLicense')
  const activeConfig = DOC_CONFIGS.find((c) => c.key === activeTab)!

  const [savingField, setSavingField] = useState<FieldName | null>(null)

  // Hàm save 1 doctype
  const handleSave = async (field: FieldName, docType: BrandDocumentType) => {
    const item = getValues(field)
    if (!item) return
    try {
      setSavingField(field)
      const savedItem = await onSaveDocument(docType, item)
      setSavingField(null)
      if (savedItem) {
        resetField(field, { defaultValue: savedItem })
      }
    } catch {
      setSavingField(null)
    }
  }

  return (
    <div className='mx-auto w-full'>
      <div className='flex flex-col md:flex-row gap-6 items-stretch mb-8'>
        {/* Danh sách các docs theo từng doctype */}
        <div className='w-full md:w-52 shrink-0 flex flex-row md:flex-col gap-2 border-b md:border-b-0 md:border-r border-border pb-4 md:pb-0 md:pr-4 overflow-x-auto md:show-scrollbar'>
          {DOC_CONFIGS.map((config) => {
            const hasBackendDoc = documents.some(
              (d) => d.documentType === config.docType
            )
            const isSaved = hasBackendDoc && !dirtyFields[config.key]
            const isActive = activeTab === config.key

            return (
              <div
                key={config.key}
                onClick={() => setActiveTab(config.key)}
                className={`flex-1 md:flex-initial flex flex-col gap-1.5 p-3 rounded-sm border cursor-pointer transition-all duration-200 min-w-40 md:min-w-0 ${
                  isActive
                    ? 'border-brand bg-brand-subtle shadow-xs'
                    : 'border-border hover:border-brand-hover hover:/50'
                }`}
              >
                <span
                  className={`text-xs font-bold ${
                    isActive ? 'text-brand' : 'text-text-muted'
                  }`}
                >
                  {config.shortLabel}
                </span>
                <span
                  className={`self-start inline-flex items-center px-2 py-0.5 rounded-full text-[9px] font-bold ${
                    isSaved
                      ? 'bg-success-50 text-success-700 border border-success-500/20'
                      : ' text-text-subtle border border-border'
                  }`}
                >
                  {isSaved ? 'Đã lưu' : 'Chưa lưu'}
                </span>
              </div>
            )
          })}
        </div>

        {/* Right Side Detail Form */}
        <div className='flex-1 min-h-75 flex flex-col justify-start'>
          <Controller
            key={activeConfig.key}
            name={activeConfig.key}
            control={control}
            render={({ field, fieldState }) => (
              <KybDocumentUploader
                label={activeConfig.fullLabel}
                hint={activeConfig.hint}
                field={field}
                maxFiles={activeConfig.maxFiles}
                isDirty={fieldState.isDirty}
                hasBackendDoc={documents.some(
                  (d) => d.documentType === activeConfig.docType
                )}
                onSave={() =>
                  handleSave(activeConfig.key, activeConfig.docType)
                }
                isSaving={isSavingDoc && savingField === activeConfig.key}
              />
            )}
          />
        </div>
      </div>
    </div>
  )
}
