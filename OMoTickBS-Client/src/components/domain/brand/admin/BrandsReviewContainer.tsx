import { FileText } from 'lucide-react'
import { useAdminBrandReview } from './hooks/useAdminBrandReview'
import BrandReviewList from './BrandReviewList'
import BrandReviewDetail from './BrandReviewDetail'

export default function BrandsReviewContainer() {
  const {
    selectedBrandId,
    setSelectedBrandId,
    page,
    size,
    queueData,
    isLoadingQueue,
    handlePageChange,
    detailData,
    isLoadingDetail,
    approveBrand,
    isApproving,
    rejectBrand,
    isRejecting
  } = useAdminBrandReview()

  const pendingCount = queueData?.data?.length ?? 0

  const handleBrandClick = (id: string) => {
    setSelectedBrandId(id)
  }

  return (
    <div className='flex h-[calc(100vh-112px)] m-6 gap-6'>
      {/* ─── LEFT PANEL: LIST ──────────────────────────────── */}
      <BrandReviewList
        queueData={queueData}
        isLoadingQueue={isLoadingQueue}
        selectedBrandId={selectedBrandId}
        onBrandClick={handleBrandClick}
        page={page}
        size={size}
        onPageChange={handlePageChange}
      />

      {/* ─── RIGHT PANEL: SCROLLABLE DETAIL VIEW ─────────────────────────── */}
      <div className='flex-1 rounded-sm bg-surface shadow-sm border border-border flex flex-col'>
        {selectedBrandId ? (
          <div className='flex-1 overflow-y-auto no-scrollbar'>
            <BrandReviewDetail
              detailData={detailData}
              isLoadingDetail={isLoadingDetail}
              approveBrand={approveBrand}
              isApproving={isApproving}
              rejectBrand={rejectBrand}
              isRejecting={isRejecting}
            />
          </div>
        ) : (
          <div className='flex-1 flex flex-col items-center justify-center p-8 text-center'>
            <div className='max-w-md space-y-3'>
              <div className='inline-flex h-16 w-16 items-center justify-center rounded-full bg-brand/10 text-brand mb-2 animate-pulse'>
                <FileText className='h-8 w-8' />
              </div>
              <h3 className='text-xl font-bold text-text'>
                Có {pendingCount} đơn xét duyệt đang chờ
              </h3>
              <p className='text-sm text-text-muted leading-relaxed'>
                Vui lòng chọn một thương hiệu đối tác ở danh sách bên trái để
                kiểm tra chi tiết hồ sơ pháp lý và tiến hành phê duyệt hoặc từ
                chối đơn.
              </p>
            </div>
          </div>
        )}
      </div>
    </div>
  )
}
