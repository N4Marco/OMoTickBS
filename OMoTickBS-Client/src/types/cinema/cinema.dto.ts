import type {
  VerificationStatus,
  VerificationMediaDto,
  MediaType
} from '@/types/shared/enums'

/**
 * Trạng thái hồ sơ rạp chiếu phim.
 */
export type CinemaStatus = 'DRAFT' | 'PENDING' | 'ACTIVE'

/**
 * Loại tài liệu pháp lý của rạp chiếu phim.
 */
export type CinemaDocumentType =
  | 'BRANCH_BUSINESS_CERTIFICATE'
  | 'FIRE_SAFETY_CERTIFICATE'
  | 'FOOD_SAFETY_LICENSE'
  | 'PREMISES_LEASE_CONTRACT'
  | 'CINEMA_LOCATION_LICENSE'

// ─── Requests ────────────────────────────────────────────────────────────────

/**
 * Payload tạo mới chi nhánh rạp (cinema draft).
 */
export interface CinemaKybCreateRequest {
  name: string
  description?: string | null
  hotline?: string | null
  address: string
  provinceName: string
  lat: number
  lng: number
}

/**
 * Payload cập nhật thông tin rạp.
 */
export interface CinemaKybUpdateRequest {
  name?: string | null
  description?: string | null
  hotline?: string | null
  address?: string | null
  provinceName?: string | null
  lat?: number | null
  lng?: number | null
  sameAsBrand?: boolean
  removeLogo?: boolean
  logo?: File | null
}

/**
 * Payload tải lên tài liệu pháp lý rạp.
 */
export interface CinemaDocumentUploadRequest {
  files: File[]
  note?: string
  documentNumber?: string
  legalRepresentativeName?: string
  issueDate?: string
  expiryDate?: string
}

/**
 * Payload cập nhật tài liệu pháp lý rạp.
 */
export interface CinemaDocumentUpdateRequest {
  newFiles?: File[]
  retainedIds?: string[]
  deletedIds?: string[]
  note?: string
  documentNumber?: string
  legalRepresentativeName?: string
  issueDate?: string
  expiryDate?: string
}

// ─── Responses ───────────────────────────────────────────────────────────────

/**
 * Dữ liệu trả về sau khi tạo mới chi nhánh rạp thành công.
 */
export interface CinemaKybCreateResponse {
  cinemaId: string
  name: string
  address: string
  provinceName: string
  lat: number
  lng: number
  logoUrl: string | null
  isPrimary: boolean
  createdAt: string
}

/**
 * Dữ liệu trả về sau khi cập nhật thông tin rạp.
 */
export interface CinemaKybUpdateResponse {
  name: string
  address: string
  provinceName: string
  lat: number
  lng: number
  logoUrl: string | null
}

/**
 * Dữ liệu trả về sau khi nộp hồ sơ rạp để phê duyệt.
 */
export interface CinemaKybSubmitResponse {
  status: CinemaStatus
  submittedAt: string
}

/**
 * Dữ liệu tổng quan rạp dành cho brand owner.
 */
export interface CinemaKybOwnerSummaryDto {
  id: string
  name: string
  logoUrl: string | null
  isPrimary: boolean
  status: CinemaStatus
  verifyAt: string | null
  verifyBy: string | null
  submittedAt: string | null
  createdAt: string
  rejectionMessage: string | null
}

// ─── DTO lồng nhau dùng trong CinemaKybOwnerDetailResponse ──────────────────

export interface CKybODVerificationMediaDto {
  id: string
  fileUrl: string
  fileType: MediaType
}

export interface CKybODDocumentDto {
  id: string
  documentType: CinemaDocumentType
  documentNumber: string | null
  legalRepresentativeName: string | null
  issueDate: string | null
  expiryDate: string | null
  documentNote: string | null
  medias: CKybODVerificationMediaDto[]
}

/**
 * Thông tin đầy đủ hồ sơ rạp dành cho brand owner xem.
 */
export interface CinemaKybOwnerDetailResponse {
  id: string
  name: string
  logoUrl: string | null
  description: string | null
  hotline: string | null
  address: string
  provinceName: string
  lat: number
  lng: number
  status: CinemaStatus
  rejectionMessage: string | null
  submittedAt: string | null
  documents: CKybODDocumentDto[]
}

/**
 * Dữ liệu trả về sau khi upload tài liệu rạp lần đầu.
 */
export interface CinemaDocKybUploadResponse {
  id: string
  documentNumber: string | null
  legalRepresentativeName: string | null
  issueDate: string | null
  expiryDate: string | null
  createdAt: string
  documentNote: string | null
  medias: VerificationMediaDto[]
}

/**
 * Dữ liệu trả về sau khi cập nhật tài liệu rạp.
 */
export interface CinemaDocKybUpdateResponse {
  documentNumber: string | null
  legalRepresentativeName: string | null
  issueDate: string | null
  expiryDate: string | null
  createdAt: string
  documentNote: string | null
  medias: VerificationMediaDto[]
}

// ─── Public Cinema DTOs ───────────────────────────────────────────────────────

/**
 * Thông tin tổng quan rạp dành cho guest/member.
 */
export interface CinemaPublicSummaryResponse {
  cinemaId: string
  name: string
  address: string
  provinceName: string
  lat: number
  lng: number
  logoUrl: string | null
  isPrimary: boolean
  distance: number | null
}

/**
 * Thông tin chi tiết rạp dành cho guest/member.
 */
export interface CinemaPublicDetailResponse {
  cinemaId: string
  name: string
  description: string | null
  hotline: string | null
  address: string
  provinceName: string
  lat: number
  lng: number
  logoUrl: string | null
  isPrimary: boolean
  distance: number | null
}

/**
 * Tham số tọa độ để lấy danh sách rạp gần vị trí hiện tại.
 */
export interface GetPublicCinemasParams {
  lat: number
  lng: number
}

// ─── Admin Review DTOs ────────────────────────────────────────────────────────

export interface CRSBrandDto {
  id: string
  name: string
  logoUrl: string | null
}

/**
 * Bản ghi rút gọn hồ sơ rạp trong hàng chờ admin phê duyệt.
 */
export interface CinemaReviewSummaryResponse {
  id: string
  name: string
  address: string
  provinceName: string
  status: CinemaStatus
  brand: CRSBrandDto
  submittedAt: string | null
}

export interface CRDVerificationMediaDto {
  id: string
  fileUrl: string
  fileType: MediaType
}

export interface CRDDocumentDto {
  id: string
  documentType: CinemaDocumentType
  documentNumber: string | null
  legalRepresentativeName: string | null
  issueDate: string | null
  expiryDate: string | null
  documentNote: string | null
  verificationStatus: VerificationStatus
  medias: CRDVerificationMediaDto[]
}

export interface CRDBrandDto {
  id: string
  name: string
  logoUrl: string | null
  ownerEmail: string | null
  ownerFullName: string | null
}

/**
 * Thông tin chi tiết hồ sơ rạp để admin review và phê duyệt.
 */
export interface CinemaReviewDetailResponse {
  cinemaId: string
  name: string
  logoUrl: string | null
  description: string | null
  hotline: string | null
  address: string
  provinceName: string
  lat: number
  lng: number
  status: CinemaStatus
  submittedAt: string | null
  brand: CRDBrandDto
  documents: CRDDocumentDto[]
}

/**
 * Dữ liệu trả về sau khi admin duyệt hồ sơ rạp.
 */
export interface CinemaKybApproveResponse {
  cinemaId: string
  name: string
  status: CinemaStatus
}

/**
 * Dữ liệu trả về sau khi admin từ chối hồ sơ rạp.
 */
export interface CinemaKybRejectResponse {
  name: string
  message: string
}
