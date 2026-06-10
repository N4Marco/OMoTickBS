import { useState } from 'react'
import { Checkbox } from 'antd'
import {
  Clock,
  FileIcon,
  MapPin,
  ChevronDown,
  ChevronRight
} from 'lucide-react'
import { Marker } from 'react-map-gl/mapbox'
import { MapboxMap } from '@/components/layout/MapboxMap'
import { formatDate } from '@/utils/date.utils'
import type { BrandKybOwnerResponse } from '@/types/brand/brand.dto'
import { useMediaPreview } from '@/components/ui/MediaPreviewProvider'
import { KybTermsModal } from '@/components/shared/KybTermsModal'
import { Avatar } from '@/components/ui/Avatar'

const BRAND_DOC_MAP: Record<string, string> = {
  BUSINESS_REGISTRATION_CERTIFICATE: 'Giấy chứng nhận đăng ký doanh nghiệp',
  FILM_SCREENING_LICENSE: 'Giấy phép phổ biến phim',
  TRADEMARK_CERTIFICATE: 'Giấy chứng nhận đăng ký nhãn hiệu'
}

const CINEMA_DOC_MAP: Record<string, string> = {
  BRANCH_BUSINESS_CERTIFICATE: 'Giấy CN đăng ký kinh doanh chi nhánh',
  FIRE_SAFETY_CERTIFICATE: 'Giấy chứng nhận PCCC',
  FOOD_SAFETY_LICENSE: 'Giấy phép an toàn thực phẩm',
  PREMISES_LEASE_CONTRACT: 'Hợp đồng thuê mặt bằng',
  CINEMA_LOCATION_LICENSE: 'Giấy phép địa điểm rạp chiếu phim'
}

interface Step5PreviewOnboardingProps {
  brandDetail: BrandKybOwnerResponse | null
  isReadOnly?: boolean
  isTermsAccepted?: boolean
  onTermsAcceptedChange?: (accepted: boolean) => void
}

export function Step5PreviewOnboarding({
  brandDetail,
  isReadOnly = false,
  isTermsAccepted = false,
  onTermsAcceptedChange
}: Step5PreviewOnboardingProps) {
  const [isTermsModalOpen, setIsTermsModalOpen] = useState(false)
  const { showPreview } = useMediaPreview()
  const [isBrandDocsOpen, setIsBrandDocsOpen] = useState(false)
  const [isCinemaDocsOpen, setIsCinemaDocsOpen] = useState(false)

  if (!brandDetail) {
    return null
  }

  return (
    <div>
      {/* 1. Header Trạng thái (Nếu đang chờ duyệt) */}
      {isReadOnly && brandDetail.submittedAt && (
        <div className='rounded-sm bg-linear-to-br from-brand-hover via-brand to-tertiary p-8 text-white shadow-md relative overflow-hidden mb-6'>
          <div className='relative z-10 flex flex-col md:flex-row justify-between gap-6'>
            <div className='space-y-2'>
              <div className='inline-flex items-center gap-1.5 bg-white/20 text-white px-3 py-1 rounded-full text-xs font-bold uppercase border border-white/10 backdrop-blur-sm'>
                <Clock className='h-4 w-4 animate-spin' /> Đang chờ duyệt
              </div>
              <h1 className='text-2xl font-bold font-display'>
                Hồ sơ đang được kiểm duyệt
              </h1>
              <p className='text-white/90 text-sm'>
                Thương hiệu <strong>{brandDetail.name}</strong> đã nộp lúc{' '}
                <strong>{formatDate(brandDetail.submittedAt)}</strong>.
              </p>
            </div>
            <Clock className='h-12 w-12 text-white/30 animate-pulse hidden md:block' />
          </div>
        </div>
      )}

      {/* 2. Grid thông tin song song 2 cột */}
      <div className='grid grid-cols-1 lg:grid-cols-2 gap-6 items-start'>
        {/* Cột trái: Thông tin Brand */}
        <section className='space-y-4'>
          <h3 className='text-lg font-bold text-brand border-b border-border pb-2'>
            1. Thông tin Brand
          </h3>
          <div className='bg-surface border border-border p-5 rounded-sm flex gap-6 shadow-xs'>
            <Avatar
              src={brandDetail.logoUrl}
              userName={brandDetail.name}
              size={96}
            />
            <div className='space-y-2 text-sm flex-1'>
              <p className='text-xs font-semibold text-text-subtle uppercase'>
                Tên thương hiệu
              </p>
              <p className='text-lg font-bold text-text'>{brandDetail.name}</p>
              <p>
                <strong>Hotline:</strong> {brandDetail.hotline ?? ''}
              </p>
              <p>
                <strong>Mô tả:</strong> {brandDetail.description ?? ''}
              </p>
            </div>
          </div>

          <div className='bg-white dark:bg-surface border border-border rounded-sm shadow-sm hover:shadow-md hover:border-brand transition-all duration-200'>
            <button
              type='button'
              onClick={() => setIsBrandDocsOpen(!isBrandDocsOpen)}
              className='w-full flex items-center justify-between p-3 font-bold text-text hover:/50 transition-colors cursor-pointer text-left'
            >
              <span className='text-sm uppercase tracking-wide'>
                Tài liệu pháp lý Brand
              </span>
              {isBrandDocsOpen ? (
                <ChevronDown className='h-4 w-4 text-brand' />
              ) : (
                <ChevronRight className='h-4 w-4 text-brand' />
              )}
            </button>
            <div
              className={`transition-all duration-300 ease-in-out overflow-hidden ${
                isBrandDocsOpen
                  ? 'max-h-500 opacity-100 p-4 border-t border-border'
                  : 'max-h-0 opacity-0'
              }`}
            >
              {brandDetail.documents.map((doc) => {
                return (
                  <DocumentSection
                    key={doc.documentType}
                    label={BRAND_DOC_MAP[doc.documentType]}
                    medias={doc.medias}
                    note={doc.documentNote}
                    documentNumber={doc.documentNumber}
                    legalRepresentativeName={doc.legalRepresentativeName}
                    issueDate={doc.issueDate}
                    expiryDate={doc.expiryDate}
                    onPreview={showPreview}
                  />
                )
              })}
            </div>
          </div>
        </section>

        {/* Cột phải: Thông tin rạp chính */}
        <section className='space-y-4'>
          <h3 className='text-lg font-bold text-brand border-b border-border pb-2'>
            2. Thông tin rạp chính
          </h3>

          {/* Box 1: Thông tin cơ bản rạp chính (Bố cục đồng bộ với Brand) */}
          <div className='bg-surface border border-border p-5 rounded-sm flex gap-6 shadow-xs'>
            <Avatar
              src={brandDetail.primaryCinema?.logoUrl}
              userName={brandDetail.primaryCinema?.name ?? ''}
              size={96}
            />
            <div className='space-y-2 text-sm flex-1'>
              <p className='text-xs font-semibold text-text-subtle uppercase'>
                Tên rạp
              </p>
              <p className='text-lg font-bold text-text'>
                {brandDetail.primaryCinema?.name}
              </p>
              <p>
                <strong>Hotline:</strong>{' '}
                {brandDetail.primaryCinema?.hotline ?? ''}
              </p>
              <p>
                <strong>Mô tả:</strong>{' '}
                {brandDetail.primaryCinema?.description ?? ''}
              </p>
            </div>
          </div>

          <div className='bg-white dark:bg-surface border border-border rounded-sm shadow-sm hover:shadow-md hover:border-brand transition-all duration-200'>
            <button
              type='button'
              onClick={() => setIsCinemaDocsOpen(!isCinemaDocsOpen)}
              className='w-full flex items-center justify-between p-3 font-bold text-text hover:/50 transition-colors cursor-pointer text-left'
            >
              <span className='text-sm uppercase tracking-wide'>
                Tài liệu pháp lý rạp chính
              </span>
              {isCinemaDocsOpen ? (
                <ChevronDown className='h-4 w-4 text-brand' />
              ) : (
                <ChevronRight className='h-4 w-4 text-brand' />
              )}
            </button>
            <div
              className={`transition-all duration-300 ease-in-out overflow-hidden ${
                isCinemaDocsOpen
                  ? 'max-h-500 opacity-100 p-4 border-t border-border'
                  : 'max-h-0 opacity-0'
              }`}
            >
              {brandDetail.primaryCinema?.documents.map((doc) => {
                return (
                  <DocumentSection
                    key={doc.documentType}
                    label={CINEMA_DOC_MAP[doc.documentType]}
                    medias={doc.medias}
                    note={doc.documentNote}
                    documentNumber={doc.documentNumber}
                    legalRepresentativeName={doc.legalRepresentativeName}
                    issueDate={doc.issueDate}
                    expiryDate={doc.expiryDate}
                    onPreview={showPreview}
                  />
                )
              })}
            </div>
          </div>
        </section>
      </div>

      {/* 3. Địa điểm & Bản đồ rạp chính (Tách xuống box riêng ở dưới) */}
      {brandDetail.primaryCinema && (
        <section className='mt-6 space-y-4'>
          <h3 className='text-lg font-bold text-brand border-b border-border pb-2'>
            3. Địa điểm & Bản đồ định vị rạp chính
          </h3>
          <div className='bg-surface border border-border p-5 rounded-sm space-y-4 text-sm shadow-xs'>
            <div className='grid grid-cols-1 md:grid-cols-2 gap-4'>
              <div>
                <p className='text-xs font-semibold text-text-subtle uppercase'>
                  Địa chỉ rạp chính
                </p>
                <p className='font-bold text-text'>
                  {brandDetail.primaryCinema.address}
                </p>
              </div>
              <div>
                <p className='text-xs font-semibold text-text-subtle uppercase'>
                  Tỉnh / Thành phố
                </p>
                <p className='font-bold text-text'>
                  {brandDetail.primaryCinema.provinceName}
                </p>
              </div>
            </div>

            {/* Bản đồ định vị rạp */}
            {brandDetail.primaryCinema.lat && brandDetail.primaryCinema.lng && (
              <div className='space-y-1.5'>
                <p className='text-xs font-semibold text-text-subtle uppercase'>
                  Vị trí rạp chiếu phim
                </p>
                <div className='h-60 w-full overflow-hidden rounded-sm border border-border shadow-xs'>
                  <MapboxMap
                    latitude={brandDetail.primaryCinema.lat}
                    longitude={brandDetail.primaryCinema.lng}
                    zoom={15}
                    showSearch={false}
                  >
                    <Marker
                      longitude={brandDetail.primaryCinema.lng}
                      latitude={brandDetail.primaryCinema.lat}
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
                  </MapboxMap>
                </div>
              </div>
            )}
          </div>
        </section>
      )}

      {/* 4. Checkbox Điều khoản (Nếu không phải ReadOnly) */}
      {!isReadOnly && (
        <section className=' p-3 mt-4 rounded-sm border border-border text-text shadow-xs flex items-center gap-2'>
          <Checkbox
            checked={isTermsAccepted}
            onChange={(e) => onTermsAcceptedChange?.(e.target.checked)}
          >
            Tôi đã đọc và đồng ý với các{' '}
            <span
              className='font-semibold cursor-pointer hover:underline text-brand hover:text-brand-hover'
              onClick={(e) => {
                e.preventDefault()
                setIsTermsModalOpen(true)
              }}
            >
              điều khoản
            </span>
            .
          </Checkbox>
        </section>
      )}

      {/* Modals & Portals */}
      <KybTermsModal
        open={isTermsModalOpen}
        onClose={() => setIsTermsModalOpen(false)}
      />
    </div>
  )
}

//#region DocumentSect
export const DocumentSection = ({
  label,
  medias,
  note,
  documentNumber,
  legalRepresentativeName,
  issueDate,
  expiryDate,
  onPreview
}: {
  label: string
  medias?: { fileUrl: string; fileType?: string }[]
  note?: string | null
  documentNumber?: string | null
  legalRepresentativeName?: string | null
  issueDate?: string | null
  expiryDate?: string | null
  onPreview: (url: string) => void
}) => {
  const [isOpen, setIsOpen] = useState(false)

  if (!medias || medias.length === 0) return null

  const displayIssueDate = issueDate ? formatDate(issueDate) : ''
  const displayExpiryDate = expiryDate ? formatDate(expiryDate) : ''

  return (
    <div className='mb-3 rounded-sm border border-border /50 overflow-hidden transition-all duration-200'>
      {/* Header Clickable */}
      <button
        type='button'
        onClick={() => setIsOpen(!isOpen)}
        className='w-full flex items-center justify-between p-2 text-left text-sm font-semibold text-text hover: transition-colors cursor-pointer animate-none'
      >
        <span>{label}</span>
        {isOpen ? (
          <ChevronDown className='h-4 w-4 text-text-subtle shrink-0' />
        ) : (
          <ChevronRight className='h-4 w-4 text-text-subtle shrink-0' />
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
          {medias.map((f, idx) => {
            const isPdf =
              f.fileUrl.toLowerCase().endsWith('.pdf') || f.fileType === 'PDF'
            return (
              <div
                key={idx}
                onClick={() => onPreview(f.fileUrl)}
                className='relative w-36 h-24 shrink-0 rounded-sm border border-border bg-surface p-1 cursor-pointer hover:border-brand-hover transition-colors group'
              >
                {isPdf ? (
                  <div className='flex h-full w-full items-center justify-center rounded-sm bg-error-500/10'>
                    <FileIcon className='h-8 w-8 text-error-500' />
                  </div>
                ) : (
                  <img
                    src={f.fileUrl}
                    alt='media'
                    className='h-full w-full rounded-sm object-cover'
                  />
                )}
                <div className='absolute inset-0 bg-black/10 flex items-center justify-center opacity-0 group-hover:opacity-100 transition-opacity rounded-sm' />
              </div>
            )
          })}
        </div>

        <div className='flex flex-col gap-2 text-xs text-text-muted  p-3 rounded-sm border border-border'>
          <p>
            <strong>Số hiệu tài liệu / Đăng ký:</strong> {documentNumber ?? ''}
          </p>
          <p>
            <strong>Người đại diện pháp luật:</strong>{' '}
            {legalRepresentativeName ?? ''}
          </p>
          <p>
            <strong>Ngày cấp:</strong> {displayIssueDate}
          </p>
          <p>
            <strong>Ngày hết hạn:</strong> {displayExpiryDate}
          </p>
          <p className='md:col-span-2'>
            <strong>Ghi chú kiểm duyệt:</strong> {note ?? ''}
          </p>
        </div>
      </div>
    </div>
  )
}
