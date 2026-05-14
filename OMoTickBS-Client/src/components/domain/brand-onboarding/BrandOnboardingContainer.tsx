import { Button, Steps, Spin } from 'antd'
import {
  CheckCircle2Icon,
  AlertCircleIcon,
  ClockIcon
} from 'lucide-react'
import StepBasicInfo from './steps/StepBasicInfo'
import StepAllDocuments from './steps/StepAllDocuments'
import StepReview from './steps/StepReview'
import CinemaKybContainer from '@/components/domain/cinema-kyb/CinemaKybContainer'
import { useBrandOnboarding } from './hooks/use-brand-onboarding'
import { useAuthStore, selectIsAuthenticated } from '@/store'
import { Link } from 'react-router-dom'
import { ROUTES } from '@/constants/routes.constants'

/**
 * Danh sách các nhãn cho từng bước trong quy trình đăng ký.
 * Bước 0: Thông tin & Logo (Brand)
 * Bước 1: Tài liệu pháp lý (Brand)
 * Bước 2: Đăng ký rạp chính (Cinema KYB)
 * Bước 3: Kiểm tra & Nộp hồ sơ
 */
const STEP_LABELS = [
  { title: 'Thông tin & Logo' },
  { title: 'Tài liệu thương hiệu' },
  { title: 'Đăng ký rạp chính' },
  { title: 'Kiểm tra & Nộp' }
]

/**
 * Trang quản lý quy trình đăng ký thương hiệu rạp chiếu phim (Onboarding).
 */
export default function BrandOnboardingContainer() {
  const isAuthenticated = useAuthStore(selectIsAuthenticated)
  const {
    brandDetail,
    currentStep,
    brandId,
    formData,
    isLoading,
    stepError,
    handleBasicInfoNext,
    handleDocumentSave,
    handleDocumentsNext,
    handleFinalSubmit,
    handleBack
  } = useBrandOnboarding()

  if (!isAuthenticated) {
    return (
      <div className='flex h-[calc(100vh-64px)] flex-col items-center justify-center bg-gray-50 px-4 text-center'>
        <div className='max-w-md rounded-2xl bg-white p-8 shadow-xl shadow-gray-200/50'>
          <div className='mx-auto mb-6 flex h-16 w-16 items-center justify-center rounded-full bg-blue-50'>
            <AlertCircleIcon className='h-8 w-8 text-blue-500' />
          </div>
          <h2 className='mb-2 text-2xl font-bold text-gray-900'>
            Yêu cầu đăng nhập
          </h2>
          <p className='mb-8 text-gray-500'>
            Bạn cần đăng nhập bằng tài khoản đối tác để có thể đăng ký và quản
            lý thương hiệu rạp chiếu phim trên hệ thống OMoTick.
          </p>
          <div className='flex flex-col gap-3'>
            <Link to={ROUTES.AUTH.LOGIN}>
              <Button type='primary' size='large' className='w-full'>
                Đăng nhập ngay
              </Button>
            </Link>
            <Link to={ROUTES.AUTH.REGISTER}>
              <Button size='large' className='w-full'>
                Tạo tài khoản mới
              </Button>
            </Link>
          </div>
        </div>
      </div>
    )
  }

  if (isLoading) {
    return (
      <div className='flex h-screen items-center justify-center'>
        <Spin size='large' description='Đang tải dữ liệu...' />
      </div>
    )
  }

  return (
    <div className='flex h-[calc(100vh-64px)] overflow-hidden bg-gray-50 justify-center'>
      <main className='relative flex w-full max-w-4xl flex-col content-start overflow-y-auto p-8 lg:p-12'>
        <header className='mb-10'>
          <div className='flex justify-between items-center mb-2'>
            <h1 className='text-3xl font-extrabold tracking-tight text-gray-900'>
              {brandId ? 'Cập nhật hồ sơ' : 'Đăng ký thương hiệu mới'}
            </h1>
            {brandDetail?.status === 'ACTIVE' && (
              <span className='inline-flex items-center gap-1.5 rounded-full bg-green-50 px-3 py-1 text-sm font-medium text-green-700 ring-1 ring-inset ring-green-600/20'>
                <CheckCircle2Icon className='h-4 w-4' />
                Đã duyệt
              </span>
            )}
            {brandDetail?.status === 'PENDING' && (
              <span className='inline-flex items-center gap-1.5 rounded-full bg-blue-50 px-3 py-1 text-sm font-medium text-blue-700 ring-1 ring-inset ring-blue-600/20'>
                <ClockIcon className='h-4 w-4' />
                Chờ duyệt
              </span>
            )}
          </div>
          <p className='text-base text-gray-500'>
            Cung cấp các thông tin pháp lý cần thiết để vận hành chuỗi rạp
            chiếu phim trên hệ thống OMoTick.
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
          size='medium'
        />

        <section className='rounded-3xl border border-gray-100 bg-white py-8 px-10 shadow-xl shadow-gray-200/50 flex-1'>
          {currentStep === 0 && (
            <StepBasicInfo
              key={brandId || 'new'}
              brandId={brandId}
              defaultValues={formData.basicInfo}
              defaultLogo={formData.logo}
              onNext={handleBasicInfoNext}
            />
          )}

          {currentStep === 1 && (
            <StepAllDocuments
              key={brandId}
              defaultValues={formData.documents}
              onSaveDocument={handleDocumentSave}
              onNext={handleDocumentsNext}
              onBack={handleBack}
            />
          )}

          {/* Bước 2: Đăng ký rạp chiếu phim chính */}
          {currentStep === 2 && brandId && (
            <CinemaKybContainer
              brandId={brandId}
              brandStatus={brandDetail?.status}
            />
          )}

          {currentStep === 3 && (
            <StepReview
              key={brandId}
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
