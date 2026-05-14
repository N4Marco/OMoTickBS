import { Steps, Spin } from 'antd'
import { AlertCircleIcon, CheckCircle2Icon, ClockIcon } from 'lucide-react'
import CinemaStepBasicInfo from './steps/CinemaStepBasicInfo'
import CinemaStepDocuments from './steps/CinemaStepDocuments'
import CinemaStepReview from './steps/CinemaStepReview'
import { useCinemaKyb } from './hooks/use-cinema-kyb'

const STEP_LABELS = [
  { title: 'Thông tin rạp' },
  { title: 'Tài liệu pháp lý' },
  { title: 'Kiểm tra' }
]

interface Props {
  /** ID của thương hiệu sở hữu rạp này. */
  brandId: string
  /** Trạng thái hiện tại của brand để hiển thị badge. */
  brandStatus?: 'DRAFT' | 'PENDING' | 'ACTIVE'
}

/**
 * Container quản lý quy trình đăng ký rạp chiếu phim chính (Cinema KYB).
 * Nhận brandId từ BrandOnboardingContainer và dùng useCinemaKyb để điều phối.
 */
export default function CinemaKybContainer({ brandId, brandStatus }: Props) {
  const {
    primaryCinema,
    cinemaId,
    currentStep,
    formData,
    isLoading,
    stepError,
    handleBasicInfoNext,
    handleDocumentSave,
    handleDocumentsNext,
    handleFinalSubmit,
    handleBack
  } = useCinemaKyb(brandId)

  if (isLoading) {
    return (
      <div className='flex h-64 items-center justify-center'>
        <Spin size='large' description='Đang tải thông tin rạp...' />
      </div>
    )
  }

  return (
    <div className='flex justify-center bg-gray-50'>
      <main className='relative flex w-full max-w-4xl flex-col content-start overflow-y-auto p-8 lg:p-12'>
        <header className='mb-10'>
          <div className='flex justify-between items-center mb-2'>
            <h2 className='text-2xl font-extrabold tracking-tight text-gray-900'>
              {cinemaId ? 'Cập nhật thông tin rạp' : 'Đăng ký rạp chiếu phim chính'}
            </h2>
            {primaryCinema?.status === 'ACTIVE' && (
              <span className='inline-flex items-center gap-1.5 rounded-full bg-green-50 px-3 py-1 text-sm font-medium text-green-700 ring-1 ring-inset ring-green-600/20'>
                <CheckCircle2Icon className='h-4 w-4' />
                Đã duyệt
              </span>
            )}
            {primaryCinema?.status === 'PENDING' && (
              <span className='inline-flex items-center gap-1.5 rounded-full bg-blue-50 px-3 py-1 text-sm font-medium text-blue-700 ring-1 ring-inset ring-blue-600/20'>
                <ClockIcon className='h-4 w-4' />
                Chờ duyệt
              </span>
            )}
          </div>
          <p className='text-sm text-gray-500'>
            Cung cấp thông tin pháp lý cho rạp chiếu phim chính của thương hiệu.
          </p>
        </header>

        {stepError && (
          <div className='mb-6 rounded-xl bg-red-50 p-4 text-sm text-red-600 border border-red-200 flex items-center gap-2'>
            <AlertCircleIcon className='h-5 w-5' />
            {stepError}
          </div>
        )}

        <Steps
          current={currentStep}
          items={STEP_LABELS}
          className='mb-12'
          size='small'
        />

        <section className='rounded-3xl border border-gray-100 bg-white py-8 px-10 shadow-xl shadow-gray-200/50 flex-1'>
          {currentStep === 0 && (
            <CinemaStepBasicInfo
              key={cinemaId || 'new-cinema'}
              cinemaId={cinemaId}
              defaultValues={formData.basicInfo}
              onNext={handleBasicInfoNext}
            />
          )}

          {currentStep === 1 && (
            <CinemaStepDocuments
              key={cinemaId}
              defaultValues={formData.documents}
              onSaveDocument={handleDocumentSave}
              onNext={handleDocumentsNext}
              onBack={handleBack}
            />
          )}

          {currentStep === 2 && (
            <CinemaStepReview
              key={cinemaId}
              formData={formData}
              onBack={handleBack}
              onSubmit={handleFinalSubmit}
            />
          )}
        </section>

        <footer className='mt-8 flex justify-center'>
          <p className='rounded-full bg-gray-100 px-4 py-1 text-[11px] font-medium text-gray-400'>
            Bước {currentStep + 1} trên tổng số {STEP_LABELS.length}
          </p>
        </footer>
      </main>
    </div>
  )
}
