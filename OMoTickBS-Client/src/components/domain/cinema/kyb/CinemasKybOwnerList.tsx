import { Button, Spin } from 'antd'
import { Building2, ChevronRight, Plus, RefreshCcw } from 'lucide-react'
import type { CinemaKybOwnerSummaryDto } from '@/types/cinema/cinema.dto'
import { Avatar } from '@/components/ui/Avatar'

const STATUS_CONFIG: Record<string, { label: string; className: string }> = {
  ACTIVE: {
    label: 'Đã duyệt',
    className: 'bg-success-500/10 text-success-500 border border-success-500/20'
  },
  PENDING: {
    label: 'Chờ duyệt',
    className: 'bg-warning-500/10 text-warning-500 border border-warning-500/20'
  },
  DRAFT: {
    label: 'Bản nháp',
    className: ' text-text-muted border border-border'
  }
}

interface CinemaCardProps {
  cinema: CinemaKybOwnerSummaryDto
  isSelected: boolean
  onClick: () => void
}

function CinemaCard({ cinema, isSelected, onClick }: CinemaCardProps) {
  const isRejected = cinema.status === 'DRAFT' && !!cinema.rejectionMessage
  const statusCfg = isRejected
    ? {
        label: 'Từ chối',
        className: 'bg-error/10 text-error border border-error/20'
      }
    : (STATUS_CONFIG[cinema.status] ?? STATUS_CONFIG.DRAFT)

  const isPrimary = cinema.isPrimary
  const borderClass = isSelected
    ? 'border-brand bg-brand/5 shadow-sm'
    : isPrimary
      ? 'border-primary/40 bg-primary/5 hover:border-brand hover:shadow-sm'
      : 'border-border hover:border-brand hover:shadow-sm'

  return (
    <button
      type='button'
      onClick={onClick}
      className={`w-full text-left cursor-pointer rounded-sm border px-4 py-3.5 shadow-xs transition-all group ${borderClass}`}
    >
      <div className='flex items-center justify-between gap-2'>
        <div className='flex items-center gap-3 min-w-0'>
          <div className='shrink-0'>
            <Avatar src={cinema.logoUrl} userName={cinema.name} size={36} />
          </div>
          <div className='min-w-0'>
            <p
              className={`text-sm font-semibold truncate ${isSelected || isPrimary ? 'text-primary' : 'text-text'}`}
            >
              {cinema.name}{' '}
              {isPrimary && (
                <span className='text-[10px] bg-primary text-white px-1.5 py-0.5 rounded-sm ml-1 font-bold'>
                  CHÍNH
                </span>
              )}
            </p>

            {!isPrimary && (
              <p className='text-xs text-text-muted truncate mt-0.5'>
                Tạo lúc:{' '}
                {new Date(cinema.createdAt).toLocaleDateString('vi-VN')}
              </p>
            )}

            {!isPrimary &&
              cinema.status === 'PENDING' &&
              cinema.submittedAt && (
                <p className='text-[11px] text-text-subtle truncate mt-1'>
                  Nộp lúc:{' '}
                  {new Date(cinema.submittedAt).toLocaleDateString('vi-VN')}
                </p>
              )}

            {!isPrimary && cinema.status === 'ACTIVE' && cinema.verifyAt && (
              <p className='text-[11px] text-success-600 truncate mt-1'>
                Duyệt: {new Date(cinema.verifyAt).toLocaleDateString('vi-VN')}{' '}
                {cinema.verifyBy && `(${cinema.verifyBy})`}
              </p>
            )}

            {isPrimary && cinema.verifyAt && (
              <p className='text-[11px] text-primary/80 truncate mt-1'>
                Duyệt vào{' '}
                {new Date(cinema.verifyAt).toLocaleDateString('vi-VN')} bởi{' '}
                {cinema.verifyBy || 'Hệ thống'}
              </p>
            )}
          </div>
        </div>
        <div className='flex items-center gap-2 shrink-0'>
          {!isPrimary && (
            <span
              className={`inline-flex items-center rounded-full px-2 py-0.5 text-[11px] font-semibold ${statusCfg.className}`}
            >
              {statusCfg.label}
            </span>
          )}
          <ChevronRight
            size={14}
            className={
              isSelected || isPrimary
                ? 'text-primary'
                : 'text-text-muted group-hover:text-primary transition-colors'
            }
          />
        </div>
      </div>
    </button>
  )
}

interface CinemasKybOwnerListProps {
  cinemas: CinemaKybOwnerSummaryDto[] | undefined | null
  isLoading: boolean
  selectedCinemaId: string | null
  onSelectCinema: (id: string) => void
  onAddCinema: () => void
}

export default function CinemasKybOwnerList({
  cinemas,
  isLoading,
  selectedCinemaId,
  onSelectCinema,
  onAddCinema
}: CinemasKybOwnerListProps) {
  return (
    <aside className='w-80 shrink-0 flex flex-col border border-border rounded-sm bg-surface overflow-hidden shadow-sm'>
      {/* Header sidebar */}
      <div className='px-5 py-4 border-b border-border'>
        <h2 className='text-base font-bold text-text mb-3'>
          Rạp của thương hiệu
        </h2>
        <Button
          type={selectedCinemaId === 'new' ? 'primary' : 'default'}
          icon={<Plus size={15} />}
          onClick={onAddCinema}
          className={`w-full rounded-sm flex items-center justify-center gap-1.5 ${
            selectedCinemaId === 'new'
              ? ''
              : 'border-border text-text hover:text-primary hover:border-primary'
          }`}
        >
          Thêm rạp mới
        </Button>
      </div>

      {/* Danh sách rạp */}
      <div className='flex-1 overflow-y-auto p-3 space-y-2 show-scrollbar'>
        {isLoading ? (
          <div className='flex items-center justify-center py-12'>
            <Spin size='default' />
          </div>
        ) : !cinemas ? (
          <div className='flex flex-col items-center justify-center py-12 text-center px-4'>
            <p className='text-sm font-medium text-error mb-3'>Có lỗi xảy ra</p>
            <Button
              icon={<RefreshCcw size={14} />}
              onClick={() => window.location.reload()}
              className='flex items-center gap-1.5'
            >
              Tải lại
            </Button>
          </div>
        ) : cinemas.length > 0 ? (
          cinemas.map((cinema) => (
            <CinemaCard
              key={cinema.id}
              cinema={cinema}
              isSelected={selectedCinemaId === cinema.id}
              onClick={() => onSelectCinema(cinema.id)}
            />
          ))
        ) : (
          <div className='flex flex-col items-center justify-center py-12 text-center px-4'>
            <div className='flex h-12 w-12 items-center justify-center rounded-full border border-border mb-3'>
              <Building2 size={20} className='text-text-muted' />
            </div>
            <p className='text-sm font-medium text-text-muted'>
              Chưa có rạp nào
            </p>
            <p className='text-xs text-text-subtle mt-1'>
              Nhấn "Thêm rạp mới" để bắt đầu đăng ký
            </p>
          </div>
        )}
      </div>
    </aside>
  )
}
