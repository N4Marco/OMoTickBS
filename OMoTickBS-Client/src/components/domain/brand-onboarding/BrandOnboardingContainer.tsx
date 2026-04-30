import { Button, List, Steps, Tag, Spin, Select } from 'antd'
import {
  PlusIcon,
  Loader2Icon,
  CheckCircle2Icon,
  AlertCircleIcon,
  ClockIcon
} from 'lucide-react'
import StepBasicInfo from './steps/StepBasicInfo'
import StepAllDocuments from './steps/StepAllDocuments'
import StepReview from './steps/StepReview'
import { useBrandOnboarding } from './hooks/use-brand-onboarding'
import { useInfiniteScroll } from '@/hooks/use-infinite-scroll'
import type { BrandSummaryResponse, BrandStatus } from '@/types/brand.types'
import { useAuthStore, selectIsAuthenticated } from '@/store'
import { Link } from 'react-router-dom'
import { ROUTES } from '@/constants/routes.constants'

/**
 * Danh sách các nhãn cho từng bước trong quy trình đăng ký.
 */
const STEP_LABELS = [
  { title: 'Thông tin & Logo' },
  { title: 'Tài liệu pháp lý' },
  { title: 'Kiểm tra' }
]

/**
 * Cấu hình màu sắc nhãn trạng thái của hồ sơ.
 */
const STATUS_COLORS: Record<string, string> = {
  DRAFT: 'default',
  PENDING: 'processing',
  ACTIVE: 'success',
  REJECTED: 'error'
}

/**
 * Trang quản lý quy trình đăng ký thương hiệu rạp chiếu phim (Onboarding).
 * Hiển thị danh sách hồ sơ bên trái và nội dung form chi tiết bên phải.
 */
export default function BrandOnboardingContainer() {
  const isAuthenticated = useAuthStore(selectIsAuthenticated)
  const {
    myBrands,
    currentStep,
    brandId,
    formData,
    isLoading,
    isFetchingDetail,
    statusFilter,
    setStatusFilter,
    fetchMyBrandsNextPage,
    hasMore,
    isFetchingMore,
    handleSelectBrand,
    handleCreateNew,
    handleBasicInfoNext,
    handleDocumentSave,
    handleDocumentsNext,
    handleFinalSubmit,
    handleBack
  } = useBrandOnboarding()

  const { loadMoreRef } = useInfiniteScroll({
    onLoadMore: fetchMyBrandsNextPage,
    hasMore,
    isLoading: isFetchingMore
  })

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

  /**
   * Tính toán thông điệp trạng thái dựa trên dữ liệu hồ sơ.
   */
  const getStatusMessage = (item: BrandSummaryResponse) => {
    switch (item.status) {
      case 'DRAFT':
        if (item.documentCount < 3) {
          return {
            text: 'Cần bổ sung tài liệu',
            icon: <AlertCircleIcon className='h-3 w-3 text-orange-400' />,
            color: 'text-orange-500'
          }
        }
        return {
          text: 'Đã đủ thông tin có thể submit',
          icon: <CheckCircle2Icon className='h-3 w-3 text-blue-400' />,
          color: 'text-blue-500'
        }
      case 'PENDING':
        return {
          text: 'Đang trong quá trình xét duyệt',
          icon: <ClockIcon className='h-3 w-3 text-processing-400' />,
          color: 'text-blue-600'
        }
      case 'ACTIVE':
        return {
          text: 'Đã được duyệt, nhấn vào để quản lý brand',
          icon: <CheckCircle2Icon className='h-3 w-3 text-success-500' />,
          color: 'text-green-600'
        }
      default:
        return { text: item.status, icon: null, color: 'text-gray-500' }
    }
  }

  if (isLoading) {
    return (
      <div className='flex h-screen items-center justify-center'>
        <Spin size='large' description='Đang tải dữ liệu...' />
      </div>
    )
  }

  return (
    <div className='flex h-[calc(100vh-64px)] overflow-hidden bg-gray-50'>
      {/* Sidebar trái: Danh sách các hồ sơ yêu cầu */}
      <aside className='flex w-80 flex-col border-r border-gray-200 bg-white shadow-sm'>
        <div className='flex flex-col border-b border-gray-100 bg-white p-4 shadow-sm z-10'>
          <div className='flex items-center justify-between mb-3'>
            <h2 className='text-lg font-semibold text-gray-800'>
              Hồ sơ của tôi
            </h2>
            <Button
              type='primary'
              shape='circle'
              icon={<PlusIcon className='h-4 w-4' />}
              onClick={handleCreateNew}
              title='Tạo hồ sơ mới'
            />
          </div>
          <Select
            className='w-full'
            placeholder='Tất cả trạng thái'
            allowClear
            value={statusFilter}
            onChange={(value) => setStatusFilter(value as BrandStatus)}
            options={[
              { value: 'DRAFT', label: 'Bản nháp' },
              { value: 'PENDING', label: 'Chờ duyệt' },
              { value: 'ACTIVE', label: 'Đã duyệt' }
            ]}
          />
        </div>

        <nav className='flex-1 overflow-y-auto p-3'>
          <List
            dataSource={myBrands}
            renderItem={(item) => {
              const statusMsg = getStatusMessage(item)
              return (
                <div
                  key={item.brandId}
                  onClick={() =>
                    !isFetchingDetail && handleSelectBrand(item.brandId)
                  }
                  className={`mb-3 flex cursor-pointer flex-col rounded-xl border p-3 transition-all duration-200 ${
                    brandId === item.brandId
                      ? 'border-primary-500 bg-primary-50 ring-1 ring-primary-500 shadow-sm'
                      : 'border-gray-100 bg-white hover:border-primary-200 hover:bg-gray-50'
                  } ${isFetchingDetail ? 'cursor-wait opacity-60' : ''}`}
                >
                  <div className='flex items-center justify-between gap-2'>
                    <span className='line-clamp-1 flex-1 font-semibold text-gray-900'>
                      {item.name}
                    </span>
                    <Tag
                      color={STATUS_COLORS[item.status]}
                      className='m-0 border-none px-2 py-0 text-[10px] font-bold uppercase'
                    >
                      {item.status}
                    </Tag>
                  </div>

                  <div
                    className={`mt-2 flex items-center gap-1.5 text-[11px] font-medium ${statusMsg.color}`}
                  >
                    {statusMsg.icon}
                    <span>{statusMsg.text}</span>
                  </div>

                  <time className='mt-2 border-t border-gray-50 pt-2 text-[10px] text-gray-400'>
                    Cập nhật:{' '}
                    {new Date(item.createdAt).toLocaleDateString('vi-VN')}
                  </time>
                </div>
              )
            }}
          />

          {myBrands.length === 0 && (
            <div className='mt-12 flex flex-col items-center px-4 text-center'>
              <p className='text-sm text-gray-400'>
                Bạn chưa có hồ sơ đăng ký nào.
              </p>
              <Button type='link' onClick={handleCreateNew} className='mt-1'>
                Tạo ngay
              </Button>
            </div>
          )}

          {hasMore && (
            <div ref={loadMoreRef} className='flex justify-center py-4'>
              {isFetchingMore ? (
                <Spin size='small' />
              ) : (
                <div className='h-4 w-full' />
              )}
            </div>
          )}
        </nav>
      </aside>

      {/* Nội dung chính: Khu vực điền Form */}
      <main className='relative grid flex-1 grid-cols-[1fr_min(100%,56rem)_1fr] content-start overflow-y-auto p-8 lg:p-12'>
        {isFetchingDetail && (
          <div className='absolute inset-0 z-50 flex items-center justify-center bg-white/60 backdrop-blur-[1px]'>
            <div className='flex flex-col items-center gap-2'>
              <Loader2Icon className='h-8 w-8 animate-spin text-primary-500' />
              <span className='text-sm font-medium text-gray-500'>
                Đang tải hồ sơ...
              </span>
            </div>
          </div>
        )}

        <div className='col-start-2 w-full'>
          <header className='mb-10'>
            <h1 className='text-3xl font-extrabold tracking-tight text-gray-900'>
              {brandId ? 'Cập nhật hồ sơ' : 'Đăng ký thương hiệu mới'}
            </h1>
            <p className='mt-2 text-base text-gray-500'>
              Cung cấp các thông tin pháp lý cần thiết để vận hành chuỗi rạp
              chiếu phim trên hệ thống OMoTick.
            </p>
          </header>

          <Steps
            current={currentStep}
            items={STEP_LABELS}
            className='mb-12'
            size='medium'
          />

          <section className='rounded-3xl border border-gray-100 bg-white py-8 px-10 shadow-xl shadow-gray-200/50'>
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

            {currentStep === 2 && (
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
        </div>
      </main>
    </div>
  )
}
