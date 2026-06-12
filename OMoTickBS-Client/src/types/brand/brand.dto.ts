import type {
  VerificationStatus,
  VerificationMediaDto,
  MediaType
} from '@/types/shared/enums'

/**
 * Trạng thái hồ sơ thương hiệu.
 */
export type BrandStatus = 'DRAFT' | 'PENDING' | 'ACTIVE'

/**
 * Loại tài liệu pháp lý của thương hiệu.
 */
export type BrandDocumentType =
  | 'BUSINESS_REGISTRATION_CERTIFICATE'
  | 'FILM_SCREENING_LICENSE'
  | 'TRADEMARK_CERTIFICATE'

// ─── Requests ────────────────────────────────────────────────────────────────

/**
 * Payload tạo mới bản nháp hồ sơ thương hiệu.
 */
export interface BrandKybCreateRequest {
  name: string
  description?: string | null
  hotline?: string | null
}

/**
 * Payload cập nhật thông tin hồ sơ thương hiệu.
 */
export interface BrandKybUpdateRequest {
  name?: string | null
  description?: string | null
  hotline?: string | null
  removeLogo?: boolean
}

/**
 * Payload tải lên tài liệu pháp lý thương hiệu.
 */
export interface BrandDocumentUploadRequest {
  newFiles: File[]
  note?: string
  documentNumber?: string
  legalRepresentativeName?: string
  issueDate?: string
  expiryDate?: string
}

/**
 * Payload cập nhật tài liệu pháp lý thương hiệu.
 */
export interface BrandDocumentUpdateRequest {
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
 * Kết quả kiểm tra trùng tên thương hiệu.
 */
export interface CheckNameResponse {
  exists: boolean
}

/**
 * Dữ liệu trả về sau khi tạo mới bản nháp hồ sơ thương hiệu.
 */
export interface BrandKybCreateResponse {
  id: string
  name: string
  status: BrandStatus
  createdAt: string
}

/**
 * Dữ liệu trả về sau khi cập nhật thông tin cơ bản bản nháp.
 */
export interface BrandKybUpdateResponse {
  name: string
  logoUrl: string | null
  description: string | null
  updatedAt: string
}

/**
 * Dữ liệu trả về sau khi upload tài liệu thương hiệu lần đầu.
 */
export interface BrandDocKybUploadResponse {
  documentId: string
  documentNumber: string | null
  legalRepresentativeName: string | null
  issueDate: string | null
  expiryDate: string | null
  createdAt: string
  documentNote: string | null
  medias: VerificationMediaDto[]
}

/**
 * Dữ liệu trả về sau khi cập nhật tài liệu thương hiệu.
 */
export interface BrandDocKybUpdateResponse {
  documentNumber: string | null
  legalRepresentativeName: string | null
  issueDate: string | null
  expiryDate: string | null
  documentNote: string | null
  medias: VerificationMediaDto[]
}

// DTO lồng nhau dùng trong BrandKybOwnerResponse

export interface BODocumentDto {
  id: string
  documentType: BrandDocumentType
  documentNumber: string | null
  legalRepresentativeName: string | null
  issueDate: string | null
  expiryDate: string | null
  documentNote: string | null
  verificationStatus: VerificationStatus
  medias: VerificationMediaDto[]
}

export interface BOCinemaDocDto {
  id: string
  documentType: string
  documentNumber: string | null
  legalRepresentativeName: string | null
  issueDate: string | null
  expiryDate: string | null
  verificationStatus: VerificationStatus
  documentNote: string | null
  medias: VerificationMediaDto[]
}

export interface BOPrimaryCinemaDto {
  id: string
  name: string
  logoUrl: string | null
  description: string | null
  hotline: string | null
  address: string
  provinceName: string
  lat: number
  lng: number
  documents: BOCinemaDocDto[]
}

/**
 * Thông tin đầy đủ hồ sơ thương hiệu dành cho brand owner (người sở hữu).
 */
export interface BrandKybOwnerResponse {
  id: string
  name: string
  logoUrl: string | null
  description: string | null
  hotline: string | null
  status: BrandStatus
  rejectionMessage: string | null
  submittedAt: string | null
  createdAt: string
  documents: BODocumentDto[]
  primaryCinema: BOPrimaryCinemaDto | null
}

/**
 * Dữ liệu trả về sau khi nộp hồ sơ thương hiệu.
 */
export interface BrandKybSubmitResponse {
  status: BrandStatus
  submittedAt: string
}

/**
 * Dữ liệu trả về sau khi admin duyệt hồ sơ thương hiệu.
 */
export interface BrandKybApproveResponse {
  id: string
  name: string
  status: BrandStatus
}

/**
 * Dữ liệu trả về sau khi admin từ chối hồ sơ thương hiệu.
 */
export interface BrandKybRejectResponse {
  name: string
  message: string
}

// DTO lồng nhau dùng trong BrandReviewSummaryResponse

export interface BRSOwnerDto {
  ownerPhone: string | null
  ownerFullName: string
}

/**
 * Bản ghi rút gọn hồ sơ thương hiệu trong danh sách hàng chờ admin.
 */
export interface BrandReviewSummaryResponse {
  brandId: string
  name: string
  logoUrl: string | null
  ownerDto: BRSOwnerDto
  cinemaProvinceName: string
  cinemaAddress: string
  submittedAt: string
}

// DTO lồng nhau dùng trong BrandReviewDetailResponse

export interface BRDOwnerDto {
  id: string
  avatarUrl: string | null
  email: string
  fullName: string
}

export interface BRDVerificationMediaDto {
  id: string
  fileUrl: string
  fileType: MediaType
}

export interface BRDDocumentDto {
  id: string
  documentType: BrandDocumentType
  documentNumber: string | null
  legalRepresentativeName: string | null
  issueDate: string | null
  expiryDate: string | null
  documentNote: string | null
  verificationStatus: VerificationStatus
  medias: BRDVerificationMediaDto[]
}

export interface BRDCinemaDocDto {
  id: string
  documentType: string
  documentNumber: string | null
  legalRepresentativeName: string | null
  issueDate: string | null
  expiryDate: string | null
  verificationStatus: VerificationStatus
  documentNote: string | null
  verificationMedias: BRDVerificationMediaDto[]
}

export interface BRDPrimaryCinemaDto {
  id: string
  name: string
  logoUrl: string | null
  description: string | null
  hotline: string | null
  address: string
  provinceName: string
  lat: number
  lng: number
  documents: BRDCinemaDocDto[]
}

/**
 * Chi tiết hồ sơ thương hiệu để admin review và phê duyệt.
 */
export interface BrandReviewDetailResponse {
  id: string
  name: string
  logoUrl: string | null
  description: string | null
  hotline: string | null
  submittedAt: string
  owner: BRDOwnerDto
  documents: BRDDocumentDto[]
  primaryCinema: BRDPrimaryCinemaDto
}
