import { useState } from 'react'
import { Controller, useForm, useFormState } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import type { CinemaDocumentsFormValues } from '@/types/cinema/cinema.form'
import type { DocumentUploadItem } from '@/types/brand/brand.form'
import type { CinemaDocumentType } from '@/types/cinema/cinema.dto'
import { cinemaDocumentsSchema } from '@/schemas/cinema.schema'
import CinemaKybDocumentUploader from '../CinemaKybDocumentUploader'

type FieldName =
  | 'branchBusinessCertificate'
  | 'fireSafetyCertificate'
  | 'foodSafetyLicense'
  | 'premisesLeaseContract'
  | 'cinemaLocationLicense'

const DOC_CONFIGS = [
  {
    key: 'branchBusinessCertificate' as FieldName,
    docType: 'BRANCH_BUSINESS_CERTIFICATE' as CinemaDocumentType,
    shortLabel: 'ĐK Kinh doanh chi nhánh *',
    fullLabel: 'Giấy chứng nhận đăng ký kinh doanh chi nhánh *',
    hint: 'Do Phòng đăng ký kinh doanh cấp',
    maxFiles: 1
  },
  {
    key: 'fireSafetyCertificate' as FieldName,
    docType: 'FIRE_SAFETY_CERTIFICATE' as CinemaDocumentType,
    shortLabel: 'Giấy chứng nhận PCCC *',
    fullLabel: 'Giấy chứng nhận PCCC *',
    hint: 'Do Cảnh sát PCCC cấp',
    maxFiles: 1
  },
  {
    key: 'foodSafetyLicense' as FieldName,
    docType: 'FOOD_SAFETY_LICENSE' as CinemaDocumentType,
    shortLabel: 'Giấy phép ATTP',
    fullLabel: 'Giấy phép an toàn thực phẩm',
    hint: 'Nếu có quầy thức ăn trong rạp',
    maxFiles: 1
  },
  {
    key: 'premisesLeaseContract' as FieldName,
    docType: 'PREMISES_LEASE_CONTRACT' as CinemaDocumentType,
    shortLabel: 'Hợp đồng thuê mặt bằng',
    fullLabel: 'Hợp đồng thuê mặt bằng',
    hint: 'Hợp đồng thuê địa điểm đặt rạp',
    maxFiles: 1
  },
  {
    key: 'cinemaLocationLicense' as FieldName,
    docType: 'CINEMA_LOCATION_LICENSE' as CinemaDocumentType,
    shortLabel: 'GP địa điểm rạp',
    fullLabel: 'Giấy phép địa điểm rạp chiếu phim',
    hint: 'Do Cục Điện ảnh cấp cho địa điểm cụ thể',
    maxFiles: 1
  }
]

interface Step2CinemaDocsFormProps {
  defaultValues: CinemaDocumentsFormValues
  isLoadingNext: boolean
  onSaveDocument: (
    type: CinemaDocumentType,
    item: DocumentUploadItem
  ) => Promise<DocumentUploadItem | null>
}

export default function Step2CinemaDocsForm({
  defaultValues,
  isLoadingNext,
  onSaveDocument
}: Step2CinemaDocsFormProps) {
  const getDocItem = (key: FieldName): DocumentUploadItem => {
    const doc = defaultValues[key]
    return {
      files: [],
      existingFiles: doc?.existingFiles ?? [],
      deletedFileIds: doc?.deletedFileIds ?? [],
      note: doc?.note ?? '',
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
        branchBusinessCertificate: getDocItem('branchBusinessCertificate'),
        fireSafetyCertificate: getDocItem('fireSafetyCertificate'),
        foodSafetyLicense: getDocItem('foodSafetyLicense'),
        premisesLeaseContract: getDocItem('premisesLeaseContract'),
        cinemaLocationLicense: getDocItem('cinemaLocationLicense')
      },
      resetOptions: {
        keepDirtyValues: true
      }
    }
  )

  const { dirtyFields } = useFormState({ control })

  const [activeTab, setActiveTab] = useState<FieldName>(
    'branchBusinessCertificate'
  )
  const activeConfig = DOC_CONFIGS.find((c) => c.key === activeTab)!

  const [savingField, setSavingField] = useState<FieldName | null>(null)

  // Hàm lưu 1 cinema doc type
  const handleSave = async (field: FieldName, docType: CinemaDocumentType) => {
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
      <div className='flex flex-col md:flex-row gap-6 items-stretch'>
        {/* Danh sách các docs theo từng doctype */}
        <div className='w-full md:w-56 xl:w-64 shrink-0 flex flex-row md:flex-col gap-2 border-b md:border-b-0 md:border-r border-border pb-4 md:pb-0 md:pr-4 overflow-x-auto md:show-scrollbar'>
          {DOC_CONFIGS.map((config) => {
            const hasBackendDoc =
              (defaultValues[config.key]?.existingFiles?.length ?? 0) > 0
            const isSaved = hasBackendDoc && !dirtyFields[config.key]
            const isActive = activeTab === config.key

            return (
              <div
                key={config.key}
                onClick={() => setActiveTab(config.key)}
                className={`flex-1 md:flex-initial flex flex-col gap-1.5 p-3 rounded-sm border cursor-pointer transition-all duration-200 min-w-40 md:min-w-0 ${
                  isActive
                    ? 'border-brand bg-brand-subtle shadow-xs'
                    : 'border-border hover:border-brand-hover hover:bg-brand-subtle/50'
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
              <CinemaKybDocumentUploader
                label={activeConfig.fullLabel}
                hint={activeConfig.hint}
                field={field}
                maxFiles={activeConfig.maxFiles}
                isDirty={fieldState.isDirty}
                hasBackendDoc={
                  (defaultValues[activeConfig.key]?.existingFiles?.length ??
                    0) > 0
                }
                onSave={() =>
                  handleSave(activeConfig.key, activeConfig.docType)
                }
                isSaving={isLoadingNext && savingField === activeConfig.key}
              />
            )}
          />
        </div>
      </div>
    </div>
  )
}
