import { useState } from 'react'
import { Steps, Button, Skeleton } from 'antd'
import Step1CinemaInfoForm from './steps/Step1CinemaInfoForm'
import Step2CinemaDocsForm from './steps/Step2CinemaDocsForm'
import Step3PreviewOnboarding from './steps/Step3PreviewOnboarding'
import type {
  CinemaPreviewData,
  CinemaBasicInfoCoreValues
} from '@/types/cinema/cinema.form'
import type { DocumentUploadItem } from '@/types/brand/brand.form'
import type {
  CinemaDocumentType,
  CinemaStatus
} from '@/types/cinema/cinema.dto'

const STEP_LABELS = [
  { title: 'Thông tin rạp' },
  { title: 'Tài liệu pháp lý' },
  { title: 'Kiểm tra' }
]

interface CinemaKybOwnerDetailProps {
  selectedCinema: CinemaPreviewData | null
  selectedCinemaStatus: CinemaStatus | null
  currentStep: number
  isLoadingDetail: boolean
  isSubmitting: boolean
  handleBasicInfoNext: (values: CinemaBasicInfoCoreValues) => Promise<void>
  handleBasicInfoDirectNext: () => void
  handleDocumentSave: (
    cinemaId: string,
    type: CinemaDocumentType,
    item: DocumentUploadItem
  ) => Promise<DocumentUploadItem | null>
  handleDocumentsNext: () => void
  handleFinalSubmit: (cinemaId: string) => Promise<void>
  handleBack: () => void
}

export default function CinemaKybOwnerDetail({
  selectedCinema,
  selectedCinemaStatus,
  currentStep,
  isLoadingDetail,
  isSubmitting,
  handleBasicInfoNext,
  handleBasicInfoDirectNext,
  handleDocumentSave,
  handleDocumentsNext,
  handleFinalSubmit,
  handleBack
}: CinemaKybOwnerDetailProps) {
  const [isTermsAccepted, setIsTermsAccepted] = useState(false)

  if (isLoadingDetail) {
    return (
      <div className='flex-1 flex flex-col border border-border shadow-sm w-full'>
        <div className='px-8 py-5 border-b border-border'>
          <Skeleton
            active
            paragraph={{ rows: 1, width: '60%' }}
            title={false}
          />
        </div>
        <div className='flex-1 px-8 py-8 space-y-6'>
          <Skeleton active paragraph={{ rows: 1 }} className='max-w-md' />
          <div className='border-t border-border pt-6 space-y-4'>
            <Skeleton active paragraph={{ rows: 4 }} />
          </div>
        </div>
      </div>
    )
  }

  if (!selectedCinema) {
    return null
  }

  const hasCinemaDoc = (type: string) => {
    const doc =
      selectedCinema.documents?.[type as keyof typeof selectedCinema.documents]
    return Boolean(doc && doc.existingFiles.length > 0)
  }

  const hasStep2Completed =
    hasCinemaDoc('branchBusinessCertificate') &&
    hasCinemaDoc('fireSafetyCertificate')

  const isReadOnly =
    selectedCinemaStatus === 'PENDING' || selectedCinemaStatus === 'ACTIVE'

  return (
    <div className='flex-1 flex flex-col justify-between h-full w-full min-w-0'>
      {/* ── Header: Steps indicator ─────────────────────────────────────── */}
      {!isReadOnly && (
        <div className='flex justify-center px-6 sm:px-10 py-4 border-b border-border bg-surface shrink-0'>
          <Steps
            current={currentStep}
            items={STEP_LABELS}
            size='small'
            className='max-w-xl'
          />
        </div>
      )}

      {/* ── Main scrollable content ─────────────────────────────────────── */}
      <div className='flex justify-center items-center overflow-y-auto px-6 sm:px-10 py-8'>
        <div className={!isReadOnly && currentStep === 0 ? 'block' : 'hidden'}>
          <Step1CinemaInfoForm
            cinemaId={selectedCinema.cinemaId}
            defaultValues={selectedCinema.cinemaBasicInfo}
            onNext={handleBasicInfoNext}
            onDirectNext={handleBasicInfoDirectNext}
          />
        </div>

        <div className={!isReadOnly && currentStep === 1 ? 'block' : 'hidden'}>
          <Step2CinemaDocsForm
            defaultValues={selectedCinema.documents}
            isLoadingNext={isSubmitting}
            onSaveDocument={(type, item) =>
              handleDocumentSave(selectedCinema.cinemaId, type, item)
            }
          />
        </div>

        <div className={isReadOnly || currentStep === 2 ? 'block' : 'hidden'}>
          <Step3PreviewOnboarding
            previewValues={selectedCinema}
            cinemaStatus={selectedCinemaStatus}
            isTermsAccepted={isTermsAccepted}
            onTermsAcceptedChange={setIsTermsAccepted}
            isReadOnly={isReadOnly}
          />
        </div>
      </div>

      {/* ── Footer: Navigation buttons ──────────────────────────────────── */}
      {!isReadOnly && (
        <div className='shrink-0 px-6 sm:px-10 py-4 border-t border-border bg-surface flex items-center justify-between gap-3'>
          <p className='text-xs text-text-muted font-medium hidden sm:block'>
            Bước {currentStep + 1} / {STEP_LABELS.length}
          </p>

          <div className='flex gap-2 ml-auto'>
            <Button
              size='middle'
              onClick={handleBack}
              disabled={currentStep === 0}
              className='rounded-sm bg-surface border-border text-text hover:text-primary cursor-pointer'
            >
              Quay lại
            </Button>

            {currentStep === 0 && (
              <Button
                type='primary'
                htmlType='submit'
                form='cinema-basic-info-form'
                size='middle'
                loading={isSubmitting}
                className='rounded-sm cursor-pointer'
              >
                Tiếp theo
              </Button>
            )}

            {currentStep === 1 && (
              <Button
                type='primary'
                size='middle'
                onClick={handleDocumentsNext}
                disabled={!hasStep2Completed || isSubmitting}
                className='rounded-sm cursor-pointer'
              >
                Tiếp theo
              </Button>
            )}

            {currentStep === 2 && (
              <Button
                type='primary'
                size='middle'
                onClick={() => handleFinalSubmit(selectedCinema.cinemaId)}
                loading={isSubmitting}
                disabled={!isTermsAccepted}
                className='rounded-sm cursor-pointer'
              >
                Nộp hồ sơ rạp
              </Button>
            )}
          </div>
        </div>
      )}
    </div>
  )
}
