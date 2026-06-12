import { useState } from 'react'
import { Marker } from 'react-map-gl/mapbox'
import { MapboxMap } from '@/components/layout/MapboxMap'
import { Button, Spin } from 'antd'
import {
  Map,
  Phone,
  Check,
  X,
  FileText,
  Building2,
  User,
  MapPin,
  AlertCircle,
  Calendar
} from 'lucide-react'
import type {
  CinemaDocumentType,
  CinemaReviewDetailResponse
} from '@/types/cinema/cinema.dto'
import { formatDate } from '@/utils/date.utils'
import { useMediaPreview } from '@/components/ui/MediaPreviewProvider'
import { AdminApproveModal } from '@/components/shared/AdminApproveModal'
import { AdminRejectModal } from '@/components/shared/AdminRejectModal'
import { Avatar } from '@/components/ui/Avatar'

const CINEMA_DOC_LABELS: Record<CinemaDocumentType, string> = {
  BRANCH_BUSINESS_CERTIFICATE: 'Đăng ký Chi nhánh',
  FIRE_SAFETY_CERTIFICATE: 'Giấy chứng nhận PCCC',
  FOOD_SAFETY_LICENSE: 'An toàn Thực phẩm',
  PREMISES_LEASE_CONTRACT: 'Hợp đồng Thuê mặt bằng',
  CINEMA_LOCATION_LICENSE: 'Giấy phép Hoạt động Chiếu phim'
}

const REJECTION_PRESETS = [
  'Ảnh giấy chứng nhận đăng ký chi nhánh bị mờ hoặc mất góc.',
  'Giấy chứng nhận phòng cháy chữa cháy (PCCC) không hợp lệ hoặc đã hết hạn.',
  'Thiếu chữ ký đóng dấu giáp lai trên hợp đồng thuê mặt bằng.',
  'Tọa độ (kinh độ, vĩ độ) của rạp bị sai lệch lớn so với địa chỉ thực tế.'
]

interface CinemaReviewDetailProps {
  detailData: CinemaReviewDetailResponse | undefined
  isLoadingDetail: boolean
  approveCinema: () => Promise<unknown>
  isApproving: boolean
  rejectCinema: (reason: string) => Promise<unknown>
  isRejecting: boolean
}

export default function CinemaReviewDetail({
  detailData,
  isLoadingDetail,
  approveCinema,
  isApproving,
  rejectCinema,
  isRejecting
}: CinemaReviewDetailProps) {
  const [approveModalOpen, setApproveModalOpen] = useState(false)
  const [rejectModalOpen, setRejectModalOpen] = useState(false)
  const { showPreview } = useMediaPreview()

  const handleMediaClick = (url: string) => {
    showPreview(url)
  }

  if (isLoadingDetail) {
    return (
      <div className='flex flex-1 items-center justify-center min-h-100'>
        <Spin size='large' description='Đang tải thông tin chi tiết rạp...' />
      </div>
    )
  }

  if (!detailData) {
    return (
      <div className='flex flex-col items-center justify-center p-8 text-center text-error-500 min-h-75'>
        <AlertCircle className='h-8 w-8 mb-2' />
        <p>Không thể tải dữ liệu chi tiết của rạp này.</p>
      </div>
    )
  }

  return (
    <div className='flex flex-col pb-24 border border-border rounded-sm shadow-sm overflow-hidden relative'>
      {/* Header Banner */}
      <div className='relative bg-linear-to-br from-50% from-brand-hover via-90% via-brand to-tertiary px-8 py-10 shadow-sm border-b border-border overflow-hidden'>
        <div className='flex flex-col md:flex-row md:items-center gap-6 relative z-10'>
          <Avatar
            src={detailData.logoUrl}
            userName={detailData.name}
            size={80}
            className='shrink-0 rounded-sm border border-border shadow-md'
            allowPreview={true}
          />

          <div className='flex-1'>
            <div className='flex items-center gap-3 flex-wrap'>
              <h1 className='text-2xl font-black tracking-tight text-white'>
                {detailData.name}
              </h1>
            </div>
            <p className='text-sm text-white/90 mt-2 max-w-2xl flex items-center gap-1.5'>
              <MapPin className='h-4 w-4 text-white' />
              {detailData.address}, {detailData.provinceName}
            </p>
            <div className='flex gap-4 mt-4 text-xs text-text-subtle flex-wrap'>
              {detailData.hotline && (
                <span className='flex items-center gap-1.5 bg-white/20 text-white border border-white/10 backdrop-blur-sm px-2.5 py-1 rounded-full shadow-xs'>
                  <Phone className='h-3.5 w-3.5 text-white' />
                  Hotline: {detailData.hotline}
                </span>
              )}
              <span className='flex items-center gap-1.5 bg-white/20 text-white border border-white/10 backdrop-blur-sm px-2.5 py-1 rounded-full shadow-xs'>
                <Calendar className='h-3.5 w-3.5 text-white' />
                Gửi duyệt: {formatDate(detailData.submittedAt)}
              </span>
            </div>
          </div>
        </div>
        <div className='absolute inset-0 bg-[radial-gradient(circle_at_top_right,rgba(255,255,255,0.15),transparent_50%)]' />
      </div>

      {/* Content Container */}
      <div className='p-8 space-y-8 max-w-4xl mx-auto w-full'>
        {/* Brand and Owner Info */}
        <div>
          <h3 className='text-base font-bold text-text flex items-center gap-2 mb-4'>
            <Building2 className='h-5 w-5 text-brand' />
            Thuộc chuỗi thương hiệu & Đối tác sở hữu
          </h3>
          <div className='bg-surface border border-border p-5 rounded-sm shadow-sm space-y-4'>
            <div className='grid grid-cols-1 md:grid-cols-2 gap-6'>
              <div className='flex items-center gap-3'>
                {detailData.brand.logoUrl ? (
                  <div
                    className='h-10 w-10 shrink-0 rounded-sm  border border-border flex items-center justify-center overflow-hidden cursor-pointer group relative'
                    onClick={() =>
                      detailData.brand.logoUrl &&
                      showPreview(detailData.brand.logoUrl)
                    }
                  >
                    <img
                      src={detailData.brand.logoUrl}
                      alt={detailData.brand.name}
                      className='w-full h-full object-cover'
                    />
                    <div className='absolute inset-0 bg-black/10 flex items-center justify-center opacity-0 group-hover:opacity-100 transition-opacity rounded-sm' />
                  </div>
                ) : (
                  <div className='h-10 w-10 rounded-sm bg-brand/10 text-brand flex items-center justify-center font-bold'>
                    B
                  </div>
                )}
                <div>
                  <p className='text-[10px] text-text-subtle uppercase font-bold tracking-wider'>
                    Thương hiệu (Brand)
                  </p>
                  <p className='text-sm font-semibold text-text'>
                    {detailData.brand.name}
                  </p>
                </div>
              </div>
              <div className='flex items-center gap-3'>
                <div className='h-10 w-10 rounded-full  border border-border flex items-center justify-center text-text-muted'>
                  <User className='h-5 w-5' />
                </div>
                <div>
                  <p className='text-[10px] text-text-subtle uppercase font-bold tracking-wider'>
                    Chủ thương hiệu (Owner)
                  </p>
                  <p className='text-sm font-semibold text-text'>
                    {detailData.brand.ownerFullName} (
                    {detailData.brand.ownerEmail || 'Chưa rõ'})
                  </p>
                </div>
              </div>
            </div>
          </div>
        </div>

        {/* Map block */}
        <div>
          <h3 className='text-base font-bold text-text flex items-center gap-2 mb-4'>
            <Map className='h-5 w-5 text-brand' />
            Vị trí địa lý
          </h3>
          <div className='bg-surface border border-border p-5 rounded-sm shadow-sm'>
            {detailData.lat && detailData.lng && (
              <div className='h-60 w-full overflow-hidden rounded-sm border border-border shadow-xs'>
                <MapboxMap
                  latitude={detailData.lat}
                  longitude={detailData.lng}
                  zoom={15}
                  showSearch={false}
                >
                  <Marker
                    longitude={detailData.lng}
                    latitude={detailData.lat}
                    anchor='bottom'
                  >
                    <div className='relative flex items-center justify-center'>
                      <div className='absolute h-8 w-8 animate-ping rounded-full bg-brand opacity-30'></div>
                      <div className='relative rounded-full border-2 border-white bg-brand p-1.5 shadow-lg'>
                        <MapPin size={16} fill='white' className='text-white' />
                      </div>
                    </div>
                    <div className='mx-auto mt-0.5 h-0 w-0 border-l-[6px] border-r-[6px] border-t-8 border-l-transparent border-r-transparent border-t-brand'></div>
                  </Marker>
                </MapboxMap>
              </div>
            )}
          </div>
        </div>

        {/* Cinema Legal Documents */}
        <div>
          <h3 className='text-base font-bold text-text flex items-center gap-2 mb-4'>
            <FileText className='h-5 w-5 text-brand' />
            Hồ sơ tài liệu của Cinema
          </h3>
          <div className='grid grid-cols-1 lg:grid-cols-2 gap-4 items-start'>
            {detailData.documents.map((doc) => (
              <div
                key={doc.id}
                className='group bg-surface border border-border p-5 rounded-sm shadow-sm hover:shadow-md hover:border-brand transition-all duration-200'
              >
                <div className='flex flex-col sm:flex-row sm:items-center justify-between gap-2 pb-3 mb-4 border-b border-border'>
                  <span className='font-bold text-text text-sm flex items-center gap-2'>
                    <FileText className='h-4 w-4 text-brand' />
                    {CINEMA_DOC_LABELS[doc.documentType] || doc.documentType}
                  </span>
                </div>

                <div className='mb-4'>
                  <div className='flex flex-wrap gap-3'>
                    {doc.medias.map((media) => (
                      <div
                        key={media.id}
                        onClick={() => handleMediaClick(media.fileUrl)}
                        className='group/media relative h-20 w-28 cursor-pointer overflow-hidden rounded-sm border border-border bg-surface p-1 shadow-sm transition-colors hover:border-brand-hover'
                      >
                        {media.fileType === 'IMAGE' ? (
                          <img
                            src={media.fileUrl}
                            alt='attachment'
                            className='h-full w-full object-cover rounded-sm'
                          />
                        ) : (
                          <div className='flex h-full w-full flex-col items-center justify-center p-2 text-center rounded-sm bg-error-500/10'>
                            <FileText className='h-8 w-8 text-error-500' />
                          </div>
                        )}
                        <div className='absolute inset-0 bg-black/10 flex items-center justify-center opacity-0 group-hover/media:opacity-100 transition-opacity rounded-sm' />
                      </div>
                    ))}
                  </div>
                </div>

                <div className='flex flex-col gap-2 mb-4 text-xs text-text-muted  p-3 rounded-sm border border-border'>
                  <div className='flex justify-between items-center'>
                    <span className='text-text-subtle font-medium'>
                      Số hiệu đăng ký
                    </span>
                    <span className='font-semibold text-text text-sm'>
                      {doc.documentNumber}
                    </span>
                  </div>
                  <div className='flex justify-between items-center'>
                    <span className='text-text-subtle font-medium'>
                      Đại diện chi nhánh
                    </span>
                    <span className='font-semibold text-text text-sm'>
                      {doc.legalRepresentativeName}
                    </span>
                  </div>
                  <div className='flex justify-between items-center'>
                    <span className='text-text-subtle font-medium'>
                      Ngày cấp
                    </span>
                    <span className='font-semibold text-text text-sm'>
                      {formatDate(doc.issueDate)}
                    </span>
                  </div>
                  <div className='flex justify-between items-center'>
                    <span className='text-text-subtle font-medium'>
                      Ngày hết hạn
                    </span>
                    <span className='font-semibold text-text text-sm'>
                      {formatDate(doc.expiryDate)}
                    </span>
                  </div>
                </div>

                {doc.documentNote && (
                  <div className='bg-warning-50/10 text-warning-700 rounded-sm p-3 border border-warning-500/20 text-xs mb-0 leading-relaxed'>
                    <strong>Ghi chú tài liệu:</strong> {doc.documentNote}
                  </div>
                )}
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Bottom Actions Floating Bar */}
      <div className='absolute bottom-0 left-0 right-0 h-20 bg-surface border border-t border-border px-8 flex items-center justify-end gap-3 z-20 shadow-lg'>
        <Button
          danger
          type='primary'
          onClick={() => setRejectModalOpen(true)}
          disabled={isApproving || isRejecting}
          className='rounded-sm shadow-lg'
          icon={<X className='h-4 w-4' />}
        >
          Từ chối
        </Button>
        <Button
          type='primary'
          onClick={() => setApproveModalOpen(true)}
          disabled={isApproving || isRejecting}
          className='rounded-sm shadow-lg'
          icon={<Check className='h-4 w-4' />}
        >
          Phê duyệt
        </Button>
      </div>

      {/* ─── MODAL: REJECT REASON ────────────────────────────────────── */}
      <AdminRejectModal
        open={rejectModalOpen}
        onCancel={() => setRejectModalOpen(false)}
        onSubmit={async (reason) => {
          if (!reason.trim()) {
            return
          }
          await rejectCinema(reason)
          setRejectModalOpen(false)
        }}
        isRejecting={isRejecting}
        title='Từ chối hồ sơ KYB rạp chiếu phim'
        description='Vui lòng nhập lý do từ chối hồ sơ KYB rạp này. Lý do từ chối sẽ được lưu trữ và phản hồi trực tiếp tới đối tác để bổ sung giấy tờ thích hợp.'
        presets={REJECTION_PRESETS}
      />

      {/* ─── MODAL: APPROVE CONFIRMATION ──────────────────────────────── */}
      <AdminApproveModal
        open={approveModalOpen}
        onCancel={() => setApproveModalOpen(false)}
        onSubmit={async () => {
          await approveCinema()
          setApproveModalOpen(false)
        }}
        isApproving={isApproving}
        title='Xác nhận phê duyệt rạp chiếu phim'
        description={`Bạn có chắc chắn muốn phê duyệt hồ sơ KYB rạp "${detailData.name}"? Sau khi phê duyệt, rạp sẽ được kích hoạt hoạt động trên hệ thống.`}
      />
    </div>
  )
}
