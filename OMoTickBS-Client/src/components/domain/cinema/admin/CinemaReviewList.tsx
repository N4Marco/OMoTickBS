import { Spin, Empty } from 'antd'
import { ShieldCheck, Building2, MapPin, Clock } from 'lucide-react'
import { formatDate } from '@/utils/date.utils'
import type { CinemaReviewSummaryResponse } from '@/types/cinema/cinema.dto'
import type { ApiResponse } from '@/types/shared/api.types'

interface CinemaReviewListProps {
  queueData: ApiResponse<CinemaReviewSummaryResponse[]> | undefined
  isLoadingQueue: boolean
  selectedCinemaId: string | null
  onCinemaClick: (id: string) => void
  page: number
  size: number
  onPageChange: (newPage: number) => void
}

export default function CinemaReviewList({
  queueData,
  isLoadingQueue,
  selectedCinemaId,
  onCinemaClick,
  page,
  size,
  onPageChange
}: CinemaReviewListProps) {
  return (
    <div className='w-80 flex flex-col bg-surface border border-border rounded-sm shadow-sm overflow-hidden shrink-0'>
      {/* Header inside Left panel */}
      <div className='p-4 border-b border-border /30'>
        <h2 className='text-sm font-bold text-text flex items-center gap-2'>
          <ShieldCheck className='h-4 w-4 text-brand' />
          Duyệt KYB Cinema
        </h2>
        <p className='text-[10px] text-text-muted mt-0.5'>
          Xét duyệt hồ sơ pháp lý chi nhánh rạp
        </p>
      </div>

      {/* Vertical List */}
      <div className='flex-1 overflow-y-auto p-4 space-y-3 show-scrollbar bg-transparent'>
        {isLoadingQueue ? (
          <div className='flex h-full items-center justify-center py-8'>
            <Spin size='default' />
          </div>
        ) : !queueData?.data || queueData.data.length === 0 ? (
          <div className='flex h-full items-center justify-center py-8'>
            <Empty
              description='Hàng chờ trống'
              image={Empty.PRESENTED_IMAGE_SIMPLE}
            />
          </div>
        ) : (
          queueData.data.map((cinema) => (
            <div
              key={cinema.id}
              onClick={() => onCinemaClick(cinema.id)}
              className={`group cursor-pointer rounded-sm border p-3.5 transition-all duration-150 flex flex-col gap-2 ${
                selectedCinemaId === cinema.id
                  ? 'border-brand bg-brand/10 shadow-sm'
                  : 'border-border bg-surface hover:border-brand-hover'
              }`}
            >
              <div className='flex items-center gap-3'>
                {cinema.brand?.logoUrl ? (
                  <img
                    src={cinema.brand.logoUrl}
                    alt={cinema.name}
                    className='h-8 w-8 rounded-sm object-cover border border-border shrink-0'
                  />
                ) : (
                  <div className='flex h-8 w-8 items-center justify-center rounded-sm bg-linear-to-br from-brand via-brand-hover to-tertiary text-xs font-bold text-white shadow-sm shrink-0'>
                    {cinema.name.charAt(0).toUpperCase()}
                  </div>
                )}
                <div className='min-w-0 flex-1'>
                  <h4
                    className={`text-xs font-bold truncate transition-colors ${
                      selectedCinemaId === cinema.id
                        ? 'text-brand'
                        : 'text-text group-hover:text-brand'
                    }`}
                  >
                    {cinema.name}
                  </h4>
                  <p className='text-[10px] text-text-muted truncate mt-0.5 flex items-center gap-1.5'>
                    <Building2
                      size={11}
                      className='shrink-0 text-text-subtle'
                    />
                    Chuỗi: {cinema.brand?.name || 'Chưa rõ'}
                  </p>
                </div>
              </div>

              <div className='text-[10px] text-text-muted border-t border-border/50 pt-2 flex flex-col gap-1'>
                <div className='flex items-center gap-1.5'>
                  <MapPin size={11} className='shrink-0' />
                  <span className='truncate'>
                    Khu vực: {cinema.provinceName}
                  </span>
                </div>
                <div className='flex items-center gap-1.5'>
                  <Clock size={11} className='shrink-0' />
                  <span>{formatDate(cinema.submittedAt)}</span>
                </div>
              </div>
            </div>
          ))
        )}
      </div>

      {/* Pagination in Left Panel */}
      {queueData && (queueData.data?.length === size || page > 0) && (
        <div className='p-3 border-t border-border flex items-center justify-between /30'>
          <button
            onClick={() => onPageChange(page - 1)}
            disabled={page === 0}
            className='px-2.5 py-1 text-[11px] font-semibold text-text bg-bg border border-border rounded-sm hover: disabled:opacity-50 disabled:cursor-not-allowed transition-colors cursor-pointer'
          >
            Trước
          </button>
          <span className='text-[11px] font-medium text-text'>
            Trang {page + 1}
          </span>
          <button
            onClick={() => onPageChange(page + 1)}
            disabled={!queueData.data || queueData.data.length < size}
            className='px-2.5 py-1 text-[11px] font-semibold text-text bg-bg border border-border rounded-sm hover: disabled:opacity-50 disabled:cursor-not-allowed transition-colors cursor-pointer'
          >
            Sau
          </button>
        </div>
      )}
    </div>
  )
}
