import { useState, useEffect } from 'react'
import { useMediaPreview } from '@/components/ui/MediaPreviewProvider'
import { useFilePreview } from '@/hooks/use-file-preview'
import { KybTermsModal } from '@/components/shared/KybTermsModal'
import { Checkbox } from 'antd'
import {
  FileIcon,
  MapPin,
  ChevronDown,
  ChevronRight,
  CheckCircle2,
  Clock
} from 'lucide-react'
import { Marker } from 'react-map-gl/mapbox'
import { MapboxMap } from '@/components/layout/MapboxMap'
import type { DocumentUploadItem } from '@/types/brand/brand.form'
import type { CinemaPreviewData } from '@/types/cinema/cinema.form'
import type { CinemaStatus } from '@/types/cinema/cinema.dto'
import { formatDate } from '@/utils/date.utils'

interface CinemaFilePreviewSlotProps {
  file: File
  onPreview: (url: string, isPdf: boolean) => void
}

function CinemaFilePreviewSlot({
  file,
  onPreview
}: CinemaFilePreviewSlotProps) {
  const { previewUrl, createPreview } = useFilePreview()

  useEffect(() => {
    createPreview(file)
  }, [file, createPreview])

  if (!previewUrl) return null

  const isPdf = file.type === 'application/pdf'

  return (
    <div
      className='relative group rounded-sm border border-border p-1 bg-surface cursor-pointer hover:border-brand transition-colors'
      onClick={() => onPreview(previewUrl, isPdf)}
    >
      {isPdf ? (
        <div className='flex h-full w-full items-center justify-center rounded-sm bg-error-500/10'>
          <FileIcon className='h-8 w-8 text-error-500' />
        </div>
      ) : (
        <img
          src={previewUrl}
          alt='preview'
          className='h-full w-full rounded-sm object-cover'
        />
      )}
    </div>
  )
}

interface Step3PreviewOnboardingProps {
  previewValues: CinemaPreviewData
  cinemaStatus?: CinemaStatus | null
  isTermsAccepted?: boolean
  onTermsAcceptedChange?: (checked: boolean) => void
  isReadOnly?: boolean
}

interface CinemaDocumentItemSectionProps {
  label: string
  item: DocumentUploadItem | null
  onPreview: (url: string, isPdf: boolean) => void
}

function CinemaDocumentItemSection({
  label,
  item,
  onPreview
}: CinemaDocumentItemSectionProps) {
  const [isOpen, setIsOpen] = useState(false)

  if (!item) return null
  const activeExistingFiles = item.existingFiles.filter(
    (f) => !item.deletedFileIds.includes(f.id)
  )
  const hasFiles = activeExistingFiles.length > 0 || item.files.length > 0
  if (!hasFiles) return null

  return (
    <div className='mb-3 rounded-sm border border-border/50 overflow-hidden transition-all duration-200'>
      {/* Header Clickable */}
      <button
        type='button'
        onClick={() => setIsOpen(!isOpen)}
        className='w-full flex items-center justify-between p-3.5 text-left text-sm font-semibold text-text hover:bg-surface-container transition-colors cursor-pointer'
      >
        <span>{label}</span>
        {isOpen ? (
          <ChevronDown className='h-4 w-4 text-text-muted shrink-0' />
        ) : (
          <ChevronRight className='h-4 w-4 text-text-muted shrink-0' />
        )}
      </button>

      {/* Collapsible Content */}
      <div
        className={`transition-all duration-300 ease-in-out overflow-hidden ${
          isOpen
            ? 'max-h-250 opacity-100 border-t border-border p-4 bg-surface'
            : 'max-h-0 opacity-0'
        }`}
      >
        <div className='flex flex-wrap gap-3 mb-3'>
          {activeExistingFiles.map((f) => {
            const isPdf = f.fileType === 'PDF'
            return (
              <div
                key={f.id}
                className='relative w-36 h-24 shrink-0 rounded-sm border border-border bg-surface p-1 cursor-pointer hover:border-brand transition-colors'
                onClick={() => onPreview(f.fileUrl, isPdf)}
              >
                {isPdf ? (
                  <div className='flex h-full w-full items-center justify-center rounded-sm bg-error-500/10'>
                    <FileIcon className='h-8 w-8 text-error-500' />
                  </div>
                ) : (
                  <img
                    src={f.fileUrl}
                    alt='existing'
                    className='h-full w-full rounded-sm object-cover'
                  />
                )}
              </div>
            )
          })}
          {item.files.map((file, index) => (
            <CinemaFilePreviewSlot
              key={index}
              file={file}
              onPreview={onPreview}
            />
          ))}
        </div>

        <div className='grid grid-cols-1 md:grid-cols-2 gap-2 text-xs text-text-muted p-3 rounded-sm border border-border'>
          <p>
            <strong>Số hiệu tài liệu:</strong> {item.documentNumber ?? ''}
          </p>
          <p>
            <strong>Người đại diện pháp luật:</strong>{' '}
            {item.legalRepresentativeName ?? ''}
          </p>
          <p>
            <strong>Ngày cấp:</strong>{' '}
            {item.issueDate ? formatDate(item.issueDate) : ''}
          </p>
          <p>
            <strong>Ngày hết hạn:</strong>{' '}
            {item.expiryDate ? formatDate(item.expiryDate) : ''}
          </p>
          <p className='md:col-span-2'>
            <strong>Ghi chú:</strong> {item.note ?? ''}
          </p>
        </div>
      </div>
    </div>
  )
}

function renderStatusBanner(status: CinemaStatus | null | undefined) {
  if (status === 'ACTIVE') {
    return (
      <div className='mb-6 flex items-center gap-3 rounded-sm border border-success-500/30 bg-success-500/10 px-4 py-3'>
        <CheckCircle2 className='h-5 w-5 shrink-0 text-success-500' />
        <div>
          <p className='text-sm font-semibold text-success-500'>
            Hồ sơ đã được phê duyệt
          </p>
          <p className='text-xs text-text-muted mt-0.5'>
            Rạp chiếu phim của bạn đã được xác minh và kích hoạt trên hệ thống
            OMoTick.
          </p>
        </div>
      </div>
    )
  }
  if (status === 'PENDING') {
    return (
      <div className='mb-6 flex items-center gap-3 rounded-sm border border-warning-500/30 bg-warning-500/10 px-4 py-3'>
        <Clock className='h-5 w-5 shrink-0 text-warning-500' />
        <div>
          <p className='text-sm font-semibold text-warning-500'>
            Hồ sơ đang chờ xét duyệt
          </p>
          <p className='text-xs text-text-muted mt-0.5'>
            Chúng tôi đang xem xét hồ sơ của bạn. Thời gian xét duyệt thường từ
            1–3 ngày làm việc.
          </p>
        </div>
      </div>
    )
  }
  return null
}

export default function Step3PreviewOnboarding({
  previewValues,
  cinemaStatus,
  isTermsAccepted = false,
  onTermsAcceptedChange,
  isReadOnly = false
}: Step3PreviewOnboardingProps) {
  const [isTermsModalOpen, setIsTermsModalOpen] = useState(false)
  const { showPreview } = useMediaPreview()
  const [isDocsOpen, setIsDocsOpen] = useState(false)

  const headingText = isReadOnly
    ? 'Chi tiết hồ sơ rạp chiếu'
    : 'Kiểm tra thông tin rạp'
  const subText = isReadOnly
    ? 'Thông tin hồ sơ KYB của rạp chiếu phim.'
    : 'Vui lòng xem lại trước khi nộp hồ sơ đăng ký rạp chiếu phim.'

  return (
    <div>
      <h2 className='mb-1 text-xl font-semibold text-text font-display'>
        {headingText}
      </h2>
      <p className='mb-4 text-sm text-text-muted'>{subText}</p>
      {renderStatusBanner(cinemaStatus)}

      <div className='space-y-6'>
        <section>
          <h3 className='mb-3 text-lg font-medium text-brand border-b border-border pb-2'>
            1. Thông tin cơ bản
          </h3>
          <div className='bg-surface border border-border p-5 space-y-4 text-sm shadow-xs rounded-sm'>
            <div className='grid grid-cols-2 gap-4'>
              <div className='col-span-2'>
                <p className='text-xs text-text-muted uppercase font-semibold'>
                  Tên rạp
                </p>
                <p className='text-base font-bold text-text'>
                  {previewValues.cinemaBasicInfo.name}
                </p>
              </div>
              <div className='col-span-2'>
                <p className='text-xs text-text-muted uppercase font-semibold'>
                  Địa chỉ
                </p>
                <p className='text-text'>
                  {previewValues.cinemaBasicInfo.address}
                </p>
              </div>
              <div>
                <p className='text-xs text-text-muted uppercase font-semibold'>
                  Tỉnh / Thành phố
                </p>
                <p className='text-text'>
                  {previewValues.cinemaBasicInfo.provinceName}
                </p>
              </div>
              <div>
                <p className='text-xs text-text-muted uppercase font-semibold'>
                  Hotline rạp
                </p>
                <p className='text-text'>
                  {previewValues.cinemaBasicInfo.hotline ?? ''}
                </p>
              </div>
              <div className='col-span-2'>
                <p className='text-xs text-text-muted uppercase font-semibold'>
                  Mô tả rạp
                </p>
                <p className='text-text'>
                  {previewValues.cinemaBasicInfo.description ?? ''}
                </p>
              </div>
            </div>

            {/* Bản đồ định vị rạp */}
            <div
              className={`space-y-1.5 ${
                previewValues.cinemaBasicInfo.lat &&
                previewValues.cinemaBasicInfo.lng
                  ? 'block'
                  : 'hidden'
              }`}
            >
              <p className='text-xs text-text-muted uppercase font-semibold'>
                Vị trí rạp chiếu phim
              </p>
              <div className='h-60 w-full overflow-hidden rounded-sm border border-border shadow-xs'>
                <MapboxMap
                  latitude={previewValues.cinemaBasicInfo.lat || 21.028511}
                  longitude={previewValues.cinemaBasicInfo.lng || 105.804817}
                  zoom={15}
                  showSearch={false}
                >
                  {previewValues.cinemaBasicInfo.lat ? (
                    <Marker
                      longitude={previewValues.cinemaBasicInfo.lng}
                      latitude={previewValues.cinemaBasicInfo.lat}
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
                      {/* Pin tail */}
                      <div className='mx-auto mt-0.5 h-0 w-0 border-l-[6px] border-r-[6px] border-t-8 border-l-transparent border-r-transparent border-t-brand'></div>
                    </Marker>
                  ) : null}
                </MapboxMap>
              </div>
            </div>
          </div>
        </section>

        <section>
          <div className='bg-surface border border-border rounded-sm overflow-hidden shadow-xs'>
            <button
              type='button'
              onClick={() => setIsDocsOpen(!isDocsOpen)}
              className='w-full flex items-center justify-between p-4 text-left font-medium hover:bg-surface-container/50 transition-colors cursor-pointer'
            >
              <span className='text-lg font-medium text-brand'>
                2. Tài liệu pháp lý
              </span>
              {isDocsOpen ? (
                <ChevronDown className='h-5 w-5 text-brand shrink-0' />
              ) : (
                <ChevronRight className='h-5 w-5 text-brand shrink-0' />
              )}
            </button>
            <div
              className={`transition-all duration-300 ease-in-out overflow-hidden ${
                isDocsOpen
                  ? 'max-h-500 opacity-100 p-5 bg-transparent border-t border-border'
                  : 'max-h-0 opacity-0'
              }`}
            >
              <CinemaDocumentItemSection
                label='Giấy CN đăng ký kinh doanh chi nhánh'
                item={previewValues.documents.branchBusinessCertificate}
                onPreview={(url) => showPreview(url)}
              />
              <CinemaDocumentItemSection
                label='Giấy chứng nhận PCCC'
                item={previewValues.documents.fireSafetyCertificate}
                onPreview={(url) => showPreview(url)}
              />
              <CinemaDocumentItemSection
                label='Giấy phép an toàn thực phẩm'
                item={previewValues.documents.foodSafetyLicense}
                onPreview={(url) => showPreview(url)}
              />
              <CinemaDocumentItemSection
                label='Hợp đồng thuê mặt bằng'
                item={previewValues.documents.premisesLeaseContract}
                onPreview={(url) => showPreview(url)}
              />
              <CinemaDocumentItemSection
                label='Giấy phép địa điểm rạp chiếu phim'
                item={previewValues.documents.cinemaLocationLicense}
                onPreview={(url) => showPreview(url)}
              />
            </div>
          </div>
        </section>

        {!isReadOnly && (
          <section className='bg-brand-subtle p-4 rounded-sm border border-brand/20 shadow-xs'>
            <Checkbox
              checked={isTermsAccepted}
              onChange={(e) => onTermsAcceptedChange?.(e.target.checked)}
              className='text-sm text-text'
            >
              Tôi đã đọc và đồng ý với các{' '}
              <span
                className='text-brand font-semibold cursor-pointer hover:underline'
                onClick={(e) => {
                  e.stopPropagation()
                  e.preventDefault()
                  setIsTermsModalOpen(true)
                }}
              >
                điều khoản và điều kiện
              </span>{' '}
              của OMoTick.
            </Checkbox>
          </section>
        )}
      </div>

      <KybTermsModal
        open={isTermsModalOpen}
        onClose={() => setIsTermsModalOpen(false)}
      />
    </div>
  )
}
