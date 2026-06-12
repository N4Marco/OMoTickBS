import { useState } from 'react'
import { Spin, Button, Tabs } from 'antd'
import { Marker } from 'react-map-gl/mapbox'
import { MapboxMap } from '@/components/layout/MapboxMap'
import {
  Check,
  X,
  FileText,
  Phone,
  MapPin,
  Calendar,
  AlertCircle
} from 'lucide-react'
import type {
  BrandDocumentType,
  BrandReviewDetailResponse
} from '@/types/brand/brand.dto'
import { formatDate } from '@/utils/date.utils'
import { useMediaPreview } from '@/components/ui/MediaPreviewProvider'
import { AdminApproveModal } from '@/components/shared/AdminApproveModal'
import { AdminRejectModal } from '@/components/shared/AdminRejectModal'
import { Avatar } from '@/components/ui/Avatar'

const BRAND_DOC_LABELS: Record<BrandDocumentType, string> = {
  BUSINESS_REGISTRATION_CERTIFICATE: 'Đăng ký Doanh nghiệp',
  FILM_SCREENING_LICENSE: 'Giấy phép Phổ biến Phim',
  TRADEMARK_CERTIFICATE: 'Đăng ký Nhãn hiệu'
}

const CINEMA_DOC_LABELS: Record<string, string> = {
  BRANCH_BUSINESS_CERTIFICATE: 'Đăng ký Chi nhánh',
  FIRE_SAFETY_CERTIFICATE: 'Giấy chứng nhận PCCC',
  FOOD_SAFETY_LICENSE: 'An toàn Thực phẩm',
  PREMISES_LEASE_CONTRACT: 'Hợp đồng Thuê mặt bằng',
  CINEMA_LOCATION_LICENSE: 'Giấy phép Hoạt động Chiếu phim'
}

const REJECTION_PRESETS = [
  'Ảnh tài liệu tải lên bị mờ, không thể đọc rõ thông tin.',
  'Thông tin đăng ký không khớp với giấy tờ pháp lý cung cấp.',
  'Thiếu chữ ký hoặc dấu đỏ xác nhận của người đại diện pháp luật.',
  'Tài liệu pháp lý đã hết hạn hoặc không còn hiệu lực.'
]

interface BrandReviewDetailProps {
  detailData: BrandReviewDetailResponse | undefined
  isLoadingDetail: boolean
  approveBrand: () => Promise<unknown>
  isApproving: boolean
  rejectBrand: (reason: string) => Promise<unknown>
  isRejecting: boolean
}

export default function BrandReviewDetail({
  detailData,
  isLoadingDetail,
  approveBrand,
  isApproving,
  rejectBrand,
  isRejecting
}: BrandReviewDetailProps) {
  const [approveModalOpen, setApproveModalOpen] = useState(false)
  const [rejectModalOpen, setRejectModalOpen] = useState(false)
  const [activeTab, setActiveTab] = useState<
    'brand' | 'cinema' | 'owner' | 'action'
  >('brand')

  const { showPreview } = useMediaPreview()

  if (isLoadingDetail) {
    return (
      <div className='flex flex-1 items-center justify-center min-h-100'>
        <Spin size='large' description='Đang tải thông tin chi tiết...' />
      </div>
    )
  }

  if (!detailData) {
    return (
      <div className='flex flex-col items-center justify-center p-8 text-center text-error-500 min-h-75'>
        <AlertCircle className='h-8 w-8 mb-2' />
        <p>Không thể tải dữ liệu chi tiết của thương hiệu này.</p>
      </div>
    )
  }

  const handleMediaClick = (url: string) => {
    showPreview(url)
  }

  return (
    <div className='flex flex-col overflow-hidden relative'>
      {/* Dynamic Header Banner */}
      <div className='relative bg-linear-to-br from-brand-hover from-55% via-brand via-80% to-tertiary px-8 py-10 text-white shadow-sm border-b border-border overflow-hidden'>
        <div className='h-30 flex flex-col md:flex-row md:items-center gap-6 relative z-10'>
          {activeTab === 'cinema' && detailData.primaryCinema ? (
            <>
              <Avatar
                src={detailData.primaryCinema.logoUrl}
                userName={detailData.primaryCinema.name}
                size={80}
                allowPreview={true}
              />
              <div className='flex-1'>
                <div className='flex items-center flex-wrap'>
                  <h1 className='text-2xl font-black tracking-tight font-display text-white'>
                    {detailData.primaryCinema.name}
                  </h1>
                </div>
                <p className='text-sm text-white/90 mt-2 max-w-2xl line-clamp-2 leading-relaxed'>
                  {detailData.primaryCinema.address},{' '}
                  {detailData.primaryCinema.provinceName}
                </p>
                <div className='flex gap-4 mt-2 text-xs text-text-subtle flex-wrap'>
                  {detailData.primaryCinema.hotline && (
                    <span className='flex items-center gap-1.5 bg-white/20 text-white border border-white/10 backdrop-blur-sm px-2.5 py-1 rounded-full shadow-xs'>
                      <Phone className='h-3.5 w-3.5 text-white' />
                      Hotline: {detailData.primaryCinema.hotline}
                    </span>
                  )}
                </div>
              </div>
            </>
          ) : activeTab === 'owner' ? (
            <>
              <Avatar
                src={detailData.owner.avatarUrl}
                userName={detailData.owner.fullName}
                size={80}
                allowPreview={true}
              />
              <div className='flex-1'>
                <div className='flex items-center flex-wrap'>
                  <h1 className='text-2xl font-black tracking-tight font-display text-white'>
                    {detailData.owner.fullName}
                  </h1>
                </div>
                <p className='text-sm text-white/90 mt-2 max-w-2xl line-clamp-2 leading-relaxed'>
                  Email liên hệ: {detailData.owner.email}
                </p>
              </div>
            </>
          ) : activeTab === 'brand' ? (
            <>
              <Avatar
                src={detailData.logoUrl}
                userName={detailData.name}
                size={80}
                allowPreview={true}
              />
              <div className='flex-1'>
                <div className='flex items-center flex-wrap'>
                  <h1 className='text-2xl font-black tracking-tight font-display text-white'>
                    {detailData.name}
                  </h1>
                </div>
                <p className='text-sm text-white/90 mt-2 max-w-2xl line-clamp-2 leading-relaxed'>
                  {detailData.description || 'Không có mô tả chi tiết.'}
                </p>
                <div className='flex gap-4 mt-2 text-xs text-text-subtle flex-wrap'>
                  {detailData.hotline && (
                    <span className='flex items-center gap-1.5 bg-white/20 text-white border border-white/10 backdrop-blur-sm px-2.5 py-1 rounded-full shadow-xs'>
                      <Phone className='h-3.5 w-3.5 text-white' />
                      Hotline: {detailData.hotline}
                    </span>
                  )}
                  <span className='flex items-center gap-1.5 bg-white/20 text-white border border-white/10 backdrop-blur-sm px-2.5 py-1 rounded-full shadow-xs'>
                    <Calendar className='h-3.5 w-3.5 text-white' />
                    Gửi lúc: {formatDate(detailData.submittedAt)}
                  </span>
                </div>
              </div>
            </>
          ) : undefined}
        </div>
      </div>

      {/* Tabs Header */}
      <div className='px-8 bg-surface'>
        <Tabs
          activeKey={activeTab}
          onChange={(key) =>
            setActiveTab(key as 'brand' | 'cinema' | 'owner' | 'action')
          }
          items={[
            { key: 'brand', label: 'Thương hiệu' },
            { key: 'cinema', label: 'Rạp chính' },
            { key: 'owner', label: 'Người đăng ký' },
            { key: 'action', label: 'Thao tác' }
          ]}
        />
      </div>

      {/* Content Container */}
      <div className='w-full'>
        <div className='py-4 px-10 space-y-8'>
          {/* Brand Legal Documents */}
          {activeTab === 'brand' && (
            <div>
              <h3 className='text-base font-bold text-text flex items-center gap-2 mb-4'>
                <FileText className='h-5 w-5 text-brand' />
                Hồ sơ tài liệu của Brand
              </h3>
              <div className='grid grid-cols-1 lg:grid-cols-2 gap-4 items-start'>
                {detailData.documents.map((doc) => (
                  <div
                    key={doc.id}
                    className='bg-surface border border-border p-5 rounded-sm shadow-sm hover:shadow-md hover:border-brand transition-all duration-200'
                  >
                    <div className='flex flex-col sm:flex-row sm:items-center justify-between gap-2 pb-3 mb-4 border-b border-border'>
                      <span className='font-bold text-text text-sm flex items-center gap-2'>
                        <FileText className='h-4 w-4 text-brand' />
                        {BRAND_DOC_LABELS[doc.documentType]}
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
                          Số hiệu tài liệu
                        </span>
                        <span className='font-semibold text-text text-sm'>
                          {doc.documentNumber}
                        </span>
                      </div>
                      <div className='flex justify-between items-center'>
                        <span className='text-text-subtle font-medium'>
                          Đại diện pháp luật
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
          )}

          {/* Primary Cinema Info */}
          <div className={activeTab === 'cinema' ? 'block' : 'hidden'}>
            {detailData.primaryCinema && (
              <div className='space-y-5'>
                {detailData.primaryCinema.lat &&
                  detailData.primaryCinema.lng && (
                    <div>
                      <h3 className='text-base font-bold text-text flex items-center gap-2 mb-4'>
                        <MapPin className='h-5 w-5 text-brand' />
                        Bản đồ vị trí
                      </h3>
                      <div className='bg-surface border border-border p-5 rounded-sm shadow-sm'>
                        <div className='h-60 w-full overflow-hidden rounded-sm border border-border shadow-xs'>
                          <MapboxMap
                            latitude={detailData.primaryCinema.lat}
                            longitude={detailData.primaryCinema.lng}
                            zoom={15}
                            showSearch={false}
                          >
                            <Marker
                              longitude={detailData.primaryCinema.lng}
                              latitude={detailData.primaryCinema.lat}
                              anchor='bottom'
                            >
                              <div className='relative flex items-center justify-center'>
                                <div className='absolute h-8 w-8 animate-ping rounded-full bg-brand opacity-30'></div>
                                <div className='relative rounded-full border-2 border-white bg-brand p-1.5 shadow-lg'>
                                  <MapPin
                                    size={16}
                                    fill='white'
                                    className='text-white'
                                  />
                                </div>
                              </div>
                              <div className='mx-auto mt-0.5 h-0 w-0 border-l-[6px] border-r-[6px] border-t-8 border-l-transparent border-r-transparent border-t-brand'></div>
                            </Marker>
                          </MapboxMap>
                        </div>
                      </div>
                    </div>
                  )}

                {/* Cinema Documents */}
                <div>
                  <h3 className='text-base font-bold text-text flex items-center gap-2 mb-4'>
                    <FileText className='h-5 w-5 text-brand' />
                    Hồ sơ tài liệu của rạp
                  </h3>
                  <div className='grid grid-cols-1 lg:grid-cols-2 gap-4 items-start'>
                    {detailData.primaryCinema.documents.map((cDoc) => (
                      <div
                        key={cDoc.id}
                        className='bg-surface border border-border p-5 rounded-sm shadow-sm hover:shadow-md hover:border-brand transition-all duration-200'
                      >
                        <div className='flex items-center justify-between pb-2.5 mb-3 border-b border-border'>
                          <span className='text-sm font-bold text-text'>
                            {CINEMA_DOC_LABELS[cDoc.documentType] ||
                              cDoc.documentType}
                          </span>
                        </div>

                        <div className='mb-4'>
                          <div className='flex flex-wrap gap-2.5'>
                            {cDoc.verificationMedias.map((media) => (
                              <div
                                key={media.id}
                                onClick={() => handleMediaClick(media.fileUrl)}
                                className='group/media relative h-20 w-28 cursor-pointer overflow-hidden rounded-sm border border-border bg-surface p-1 shadow-sm transition-colors hover:border-brand-hover'
                              >
                                {media.fileType === 'IMAGE' ? (
                                  <img
                                    src={media.fileUrl}
                                    alt='cinema doc'
                                    className='h-full w-full object-cover rounded-sm'
                                  />
                                ) : (
                                  <div className='flex h-full w-full flex-col items-center justify-center rounded-sm bg-error-500/10'>
                                    <FileText className='h-5 w-5 text-error-500' />
                                  </div>
                                )}
                                <div className='absolute inset-0 bg-black/10 flex items-center justify-center opacity-0 group-hover/media:opacity-100 transition-opacity rounded-sm' />
                              </div>
                            ))}
                          </div>
                        </div>

                        <div className='flex flex-col gap-2 text-xs text-text-muted bg-surface p-3 rounded-sm border border-border'>
                          <div className='flex justify-between items-center'>
                            <span className='text-text-subtle font-medium'>
                              Số đăng ký
                            </span>
                            <span className='font-semibold text-text'>
                              {cDoc.documentNumber}
                            </span>
                          </div>
                          <div className='flex justify-between items-center'>
                            <span className='text-text-subtle font-medium'>
                              Đại diện
                            </span>
                            <span className='font-semibold text-text'>
                              {cDoc.legalRepresentativeName}
                            </span>
                          </div>
                          <div className='flex justify-between items-center'>
                            <span className='text-text-subtle font-medium'>
                              Ngày cấp
                            </span>
                            <span className='font-semibold text-text'>
                              {formatDate(cDoc.issueDate)}
                            </span>
                          </div>
                          <div className='flex justify-between items-center'>
                            <span className='text-text-subtle font-medium'>
                              Hết hạn
                            </span>
                            <span className='font-semibold text-text'>
                              {formatDate(cDoc.expiryDate)}
                            </span>
                          </div>
                        </div>
                      </div>
                    ))}
                  </div>
                </div>
              </div>
            )}
          </div>

          {/* Action Tab Content */}
          {activeTab === 'action' && (
            <div className='flex flex-col gap-6 items-center justify-center p-8 bg-surface border border-border rounded-sm shadow-sm'>
              <div className='text-center space-y-2 max-w-lg'>
                <AlertCircle className='h-12 w-12 text-brand mx-auto mb-4' />
                <h3 className='text-xl font-bold text-text'>
                  Xử lý hồ sơ đăng ký
                </h3>
                <p className='text-sm text-text-muted'>
                  Vui lòng kiểm tra kỹ lưỡng các thông tin pháp lý của thương
                  hiệu trước khi đưa ra quyết định phê duyệt hoặc từ chối.
                </p>
              </div>
              <div className='flex items-center gap-4 mt-4'>
                <Button
                  danger
                  size='large'
                  type='primary'
                  onClick={() => setRejectModalOpen(true)}
                  disabled={isApproving || isRejecting}
                  className='rounded-sm shadow-lg min-w-32'
                  icon={<X className='h-4 w-4' />}
                >
                  Từ chối
                </Button>
                <Button
                  size='large'
                  type='primary'
                  onClick={() => setApproveModalOpen(true)}
                  disabled={isApproving || isRejecting}
                  className='rounded-sm shadow-lg min-w-40'
                  icon={<Check className='h-4 w-4' />}
                >
                  Phê duyệt đối tác
                </Button>
              </div>
            </div>
          )}
        </div>
      </div>

      {/* ─── MODAL: REJECT REASON ────────────────────────────────────── */}
      <AdminRejectModal
        open={rejectModalOpen}
        onCancel={() => setRejectModalOpen(false)}
        onSubmit={async (reason) => {
          await rejectBrand(reason)
          setRejectModalOpen(false)
        }}
        isRejecting={isRejecting}
        title='Từ chối hồ sơ thương hiệu'
        description='Vui lòng nhập lý do từ chối hồ sơ pháp lý này. Lý do sẽ được thông báo trực tiếp đến email và trang cá nhân của đối tác để họ chỉnh sửa.'
        presets={REJECTION_PRESETS}
      />

      {/* ─── MODAL: APPROVE CONFIRMATION ──────────────────────────────── */}
      <AdminApproveModal
        open={approveModalOpen}
        onCancel={() => setApproveModalOpen(false)}
        onSubmit={async () => {
          await approveBrand()
          setApproveModalOpen(false)
        }}
        isApproving={isApproving}
        title='Xác nhận phê duyệt đối tác'
        description={`Bạn có chắc chắn muốn phê duyệt hồ sơ đối tác "${detailData.name}"? Sau khi phê duyệt, đối tác sẽ có quyền hoạt động trên hệ thống.`}
      />
    </div>
  )
}
