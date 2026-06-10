import { useState } from 'react'
import { Steps, Skeleton, Button, Divider } from 'antd'
import { AlertTriangle } from 'lucide-react'
import { useAuth } from '@/components/domain/auth/hooks/useAuth'
import { Step1BrandInfoForm } from './steps/Step1BrandInfoForm'
import { Step2BrandDocsForm } from './steps/Step2BrandDocsForm'
import { Step3CinemaInfoForm } from './steps/Step3CinemaInfoForm'
import { Step4CinemaDocsForm } from './steps/Step4CinemaDocsForm'
import { Step5PreviewOnboarding } from './steps/Step5PreviewOnboarding'
import { BrandKybIntroBanner } from './BrandKybIntroBanner'
import { useBrandKybOwner } from './hooks/useBrandKybOwner'

const STEP_LABELS = [
  { title: 'Thông tin & Logo' },
  { title: 'Tài liệu thương hiệu' },
  { title: 'Đăng ký rạp chính' },
  { title: 'Tài liệu rạp chính' },
  { title: 'Kiểm tra & Nộp' }
]

export default function BrandKybOwnerContainer() {
  const {
    currentStep,
    brandDetail,
    isLoading,
    isStepValid,
    isTermsAccepted,
    setIsTermsAccepted,
    setIsStep0FormValid,
    setIsStep2FormValid,
    handleBack,
    handleNext,
    handleCheckBrandName,
    handleSaveBrandDraft,
    isSavingBrandDraft,
    handleSaveBrandDocument,
    isSavingBrandDoc,
    handleSaveCinemaDraft,
    isSavingCinemaDraft,
    handleSaveCinemaDocument,
    isSavingCinemaDoc,
    handleFinalSubmit,
    isSubmittingFinal
  } = useBrandKybOwner()
  const { isAuthenticated } = useAuth()
  const [isRegistering, setIsRegistering] = useState(false)

  // Nếu đang load hoặc load xong nhưng đang tính toán step thì hiện skeleton
  if (isLoading) {
    return (
      <div className='flex min-h-[calc(100vh-64px)] bg-bg justify-center w-full'>
        <main className='relative flex w-full flex-col content-start p-8 lg:p-12'>
          <div className='flex flex-col md:flex-row gap-8 items-start flex-1 w-full justify-center'>
            {/* Left Sidebar Steps Skeleton */}
            <div className='w-64 shrink-0 bg-surface border border-border p-6 rounded-sm shadow-sm space-y-4'>
              <Skeleton
                active
                paragraph={{ rows: 5, width: '80%' }}
                title={false}
              />
            </div>

            {/* Main Form Content Skeleton */}
            <section className='bg-surface border border-border py-8 px-10 rounded-sm shadow-sm flex-1 flex flex-col justify-start min-h-100 w-full space-y-6'>
              <Skeleton active paragraph={{ rows: 1 }} className='max-w-md' />
              <div className='border-t border-border pt-6 space-y-4'>
                <Skeleton active paragraph={{ rows: 3 }} />
              </div>
              <div className='border-t border-border pt-6 space-y-4'>
                <Skeleton active paragraph={{ rows: 2 }} />
              </div>
              <div className='flex justify-end pt-6 border-t border-border'>
                <Skeleton.Button
                  active
                  size='large'
                  className='rounded-sm'
                  style={{ width: 120 }}
                />
              </div>
            </section>
          </div>
        </main>
      </div>
    )
  }

  // Chưa đăng nhập hoặc có đăng nhập nhưng chưa draft bao giờ thì hiện banner
  if (!isAuthenticated || (!brandDetail && !isRegistering)) {
    return (
      <BrandKybIntroBanner
        isAuthenticated={isAuthenticated}
        onStart={() => setIsRegistering(true)}
      />
    )
  }

  const isRePreview = brandDetail?.status === 'PENDING'
  const isSavingCurrentStepDoc =
    currentStep === 1 ? isSavingBrandDoc : isSavingCinemaDoc

  return (
    <div className='flex min-h-[calc(100vh-64px)] bg-bg justify-center'>
      <main className='relative flex w-full max-w-7xl flex-col content-start p-8 lg:p-12'>
        {/* Rejection message nếu có */}
        {brandDetail?.rejectionMessage && (
          <div className='mb-6 rounded-sm bg-error-50 p-4 text-sm text-error-500 border border-error-50 flex flex-col gap-1 shadow-xs'>
            <div className='flex items-center gap-2 font-bold'>
              <AlertTriangle className='h-5 w-5 text-error-500' />
              Hồ sơ cần chỉnh sửa (Yêu cầu từ ban quản trị):
            </div>
            <p className='pl-7 mt-1 font-medium  p-3 rounded-sm border border-border leading-relaxed text-text'>
              "{brandDetail.rejectionMessage}"
            </p>
          </div>
        )}

        <div className='flex flex-col md:flex-row gap-8 items-start flex-1 w-full justify-center'>
          {/* Left Sidebar Steps chỉ hiện khi không phải xem lại */}
          {!isRePreview && (
            <div className='w-68 shrink-0 flex flex-col gap-6 sticky top-6'>
              <div className='bg-surface border border-border p-6 rounded-sm shadow-sm flex flex-col'>
                <Steps
                  current={currentStep}
                  items={STEP_LABELS}
                  orientation='vertical'
                  size='small'
                />

                <Divider orientation='horizontal' style={{ margin: 0 }} />

                <div className='flex justify-around gap-2 mt-6'>
                  <Button
                    size='medium'
                    onClick={handleBack}
                    disabled={currentStep === 0}
                    className='w-full rounded-sm bg-surface border-border text-text hover: hover:text-brand cursor-pointer'
                  >
                    Quay lại
                  </Button>

                  {(currentStep === 0 || currentStep === 2) && (
                    <Button
                      type='primary'
                      htmlType='submit'
                      form={
                        currentStep === 0
                          ? 'brand-info-form'
                          : 'cinema-info-form'
                      }
                      size='medium'
                      loading={
                        currentStep === 0
                          ? isSavingBrandDraft
                          : isSavingCinemaDraft
                      }
                      disabled={!isStepValid}
                      className='w-full rounded-sm cursor-pointer'
                    >
                      Tiếp theo
                    </Button>
                  )}

                  {(currentStep === 1 || currentStep === 3) && (
                    <Button
                      type='primary'
                      size='medium'
                      onClick={handleNext}
                      disabled={!isStepValid || isSavingCurrentStepDoc}
                      className='w-full rounded-sm cursor-pointer'
                    >
                      Tiếp theo
                    </Button>
                  )}
                  {currentStep === 4 && (
                    <Button
                      type='primary'
                      size='medium'
                      onClick={handleFinalSubmit}
                      loading={isSubmittingFinal}
                      disabled={!isStepValid}
                      className='w-full rounded-sm cursor-pointer'
                    >
                      Nộp hồ sơ
                    </Button>
                  )}
                </div>
              </div>
            </div>
          )}

          <section
            className={`bg-surface border border-border py-8 px-12 rounded-sm shadow-sm flex-1 flex flex-col justify-start min-h-100 w-full`}
          >
            {currentStep === 0 && (
              <Step1BrandInfoForm
                key={brandDetail?.id || 'new'}
                brandDetail={brandDetail}
                onSave={handleSaveBrandDraft}
                onCheckName={handleCheckBrandName}
                onNext={handleNext}
                onValidChange={setIsStep0FormValid}
              />
            )}

            {currentStep === 1 && (
              <Step2BrandDocsForm
                key={brandDetail?.id}
                documents={brandDetail?.documents ?? []}
                onSaveDocument={handleSaveBrandDocument}
                isSavingDoc={isSavingBrandDoc}
              />
            )}

            {currentStep === 2 && (
              <Step3CinemaInfoForm
                key={brandDetail?.primaryCinema?.id || 'new-cinema'}
                brandLogoUrl={brandDetail?.logoUrl ?? null}
                cinemaDetail={brandDetail?.primaryCinema ?? null}
                onSave={handleSaveCinemaDraft}
                onNext={handleNext}
                onValidChange={setIsStep2FormValid}
              />
            )}

            {currentStep === 3 && (
              <Step4CinemaDocsForm
                key={brandDetail?.primaryCinema?.id}
                documents={brandDetail?.primaryCinema?.documents ?? []}
                onSaveDocument={handleSaveCinemaDocument}
                isSavingDoc={isSavingCinemaDoc}
              />
            )}

            {currentStep === 4 && (
              <Step5PreviewOnboarding
                brandDetail={brandDetail}
                isReadOnly={isRePreview}
                isTermsAccepted={isTermsAccepted}
                onTermsAcceptedChange={setIsTermsAccepted}
              />
            )}
          </section>
        </div>
      </main>
    </div>
  )
}
