import { useState } from 'react'
import { Controller, useForm, useFormState } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import type { DocumentUploadItem } from '@/types/brand/brand.form'
import type { CinemaDocumentType } from '@/types/cinema/cinema.dto'
import { cinemaDocumentsSchema } from '@/schemas/cinema.schema'
import KybDocumentUploader from '../KybDocumentUploader'
import type { BOCinemaDocDto } from '@/types/brand/brand.dto'
import type { CinemaDocumentsFormValues } from '@/types/cinema/cinema.form'

type CinemaDocFieldName =
  | 'branchBusinessCertificate'
  | 'fireSafetyCertificate'
  | 'foodSafetyLicense'
  | 'premisesLeaseContract'
  | 'cinemaLocationLicense'
const DOC_CONFIGS = [
  {
    key: 'branchBusinessCertificate' as CinemaDocFieldName,
    docType: 'BRANCH_BUSINESS_CERTIFICATE' as CinemaDocumentType,
    shortLabel: 'Đăng ký Chi nhánh *',
    fullLabel: 'Giấy chứng nhận đăng ký kinh doanh chi nhánh *',
    hint: 'Do Phòng đăng ký kinh doanh cấp — JPEG, PNG, WebP hoặc PDF, tối đa 5MB',
    maxFiles: 1
  },
  {
    key: 'fireSafetyCertificate' as CinemaDocFieldName,
    docType: 'FIRE_SAFETY_CERTIFICATE' as CinemaDocumentType,
    shortLabel: 'Giấy chứng nhận PCCC *',
    fullLabel: 'Giấy chứng nhận PCCC *',
    hint: 'Do Cảnh sát PCCC cấp — JPEG, PNG, WebP hoặc PDF, tối đa 5MB',
    maxFiles: 1
  },
  {
    key: 'foodSafetyLicense' as CinemaDocFieldName,
    docType: 'FOOD_SAFETY_LICENSE' as CinemaDocumentType,
    shortLabel: 'An toàn Thực phẩm',
    fullLabel: 'Giấy phép an toàn thực phẩm',
    hint: 'Nếu có quầy thức ăn trong rạp — JPEG, PNG, WebP hoặc PDF, tối đa 5MB',
    maxFiles: 1
  },
  {
    key: 'premisesLeaseContract' as CinemaDocFieldName,
    docType: 'PREMISES_LEASE_CONTRACT' as CinemaDocumentType,
    shortLabel: 'Hợp đồng Thuê Mặt bằng',
    fullLabel: 'Hợp đồng thuê mặt bằng',
    hint: 'Hợp đồng thuê địa điểm đặt rạp — JPEG, PNG, WebP hoặc PDF, tối đa 5MB',
    maxFiles: 1
  },
  {
    key: 'cinemaLocationLicense' as CinemaDocFieldName,
    docType: 'CINEMA_LOCATION_LICENSE' as CinemaDocumentType,
    shortLabel: 'Giấy phép Địa điểm Rạp',
    fullLabel: 'Giấy phép địa điểm rạp chiếu phim',
    hint: 'Do Cục Điện ảnh cấp cho địa điểm cụ thể — JPEG, PNG, WebP hoặc PDF, tối đa 5MB',
    maxFiles: 1
  }
]

interface Step4CinemaDocsFormProps {
  documents: BOCinemaDocDto[]
  onSaveDocument: (
    fileType: CinemaDocumentType,
    item: DocumentUploadItem
  ) => Promise<DocumentUploadItem | null>
  isSavingDoc: boolean
}

export function Step4CinemaDocsForm({
  documents,
  onSaveDocument,
  isSavingDoc
}: Step4CinemaDocsFormProps) {
  const getDocItem = (docType: CinemaDocumentType): DocumentUploadItem => {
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

  const { control, getValues, resetField } = useForm<CinemaDocumentsFormValues>(
    {
      resolver: zodResolver(cinemaDocumentsSchema),
      values: {
        branchBusinessCertificate: getDocItem('BRANCH_BUSINESS_CERTIFICATE'),
        fireSafetyCertificate: getDocItem('FIRE_SAFETY_CERTIFICATE'),
        foodSafetyLicense: getDocItem('FOOD_SAFETY_LICENSE'),
        premisesLeaseContract: getDocItem('PREMISES_LEASE_CONTRACT'),
        cinemaLocationLicense: getDocItem('CINEMA_LOCATION_LICENSE')
      },
      resetOptions: {
        keepDirtyValues: true
      }
    }
  )

  const { dirtyFields } = useFormState({ control })

  const [activeTab, setActiveTab] = useState<CinemaDocFieldName>(
    'branchBusinessCertificate'
  )
  const activeConfig = DOC_CONFIGS.find((c) => c.key === activeTab)!

  const [savingField, setSavingField] = useState<CinemaDocFieldName | null>(
    null
  )

  const handleSave = async (
    field: CinemaDocFieldName,
    fileType: CinemaDocumentType
  ): Promise<DocumentUploadItem | null> => {
    const item = getValues(field)
    setSavingField(field)
    const savedItem = await onSaveDocument(fileType, item)
    setSavingField(null)
    if (savedItem) {
      resetField(field, { defaultValue: savedItem })
    }
    return savedItem
  }

  return (
    <div className='mx-auto w-full'>
      <div className='flex flex-col md:flex-row gap-6 items-stretch min-h-95 mb-8'>
        {/* Left Side List Selection */}
        <div className='w-full md:w-72 shrink-0 flex flex-row md:flex-col gap-2 border-b md:border-b-0 md:border-r border-border pb-4 md:pb-0 md:pr-4 overflow-x-auto md:show-scrollbar'>
          {DOC_CONFIGS.map((config) => {
            const hasBackendDoc = documents.some(
              (d) => d.documentType === config.docType
            )
            const saved = hasBackendDoc && !dirtyFields[config.key]
            const active = activeTab === config.key
            return (
              <div
                key={config.key}
                onClick={() => setActiveTab(config.key)}
                className={`flex-1 md:flex-initial flex flex-col gap-1.5 p-3 rounded-sm border cursor-pointer transition-all duration-200 min-w-40 md:min-w-0 ${
                  active
                    ? 'border-brand bg-brand-subtle shadow-xs'
                    : 'border-border hover:border-brand-hover hover:/50'
                }`}
              >
                <span
                  className={`text-xs font-bold ${
                    active ? 'text-brand' : 'text-text-muted'
                  }`}
                >
                  {config.shortLabel}
                </span>
                <span
                  className={`self-start inline-flex items-center px-2 py-0.5 rounded-full text-[9px] font-bold ${
                    saved
                      ? 'bg-success-50 text-success-700 border border-success-500/20'
                      : ' text-text-subtle border border-border'
                  }`}
                >
                  {saved ? 'Đã lưu' : 'Chưa lưu'}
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
