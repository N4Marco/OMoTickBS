/**
 * Trạng thái xử lý hồ sơ thương hiệu.
 */
export type BrandStatus = 'DRAFT' | 'PENDING' | 'ACTIVE'

/**
 * Loại tài liệu pháp lý của thương hiệu.
 */
export type BrandDocumentType =
  | 'BUSINESS_REGISTRATION_CERTIFICATE'
  | 'FILM_SCREENING_LICENSE'
  | 'TRADEMARK_CERTIFICATE'

/**
 * Trạng thái xác minh của một tài liệu.
 */
export type VerificationStatus = 'DRAFT' | 'PENDING' | 'APPROVED'

/**
 * Loại phương tiện xác thực.
 */
export type MediaType = 'IMAGE' | 'PDF'

export interface VerificationMediaDto {
  id: string
  fileUrl: string
  fileType: MediaType
}

/**
 * Bản ghi rút gọn của một hồ sơ thương hiệu.
 */
export interface BrandSummaryResponse {
  brandId: string
  name: string
  status: BrandStatus
  createdAt: string
  submittedAt: string | null
  documentCount: number
}

/**
 * Dữ liệu một tài liệu pháp lý đã lưu.
 */
export interface BrandDocumentDto {
  id: string
  documentType: BrandDocumentType
  documentNumber: string | null
  legalRepresentativeName: string | null
  issueDate: string | null
  expiryDate: string | null
  documentNote: string | null
  verificationStatus: VerificationStatus
  files: VerificationMediaDto[]
}

/**
 * Thông tin chi tiết hồ sơ thương hiệu.
 */
export interface BrandResponse {
  brandId: string
  name: string
  logoUrl: string | null
  description: string | null
  status: BrandStatus
  createdAt: string
  documents?: BrandDocumentDto[] | null
}

/**
 * Kết quả kiểm tra trùng tên thương hiệu.
 */
export interface CheckNameResponse {
  exists: boolean
}

/**
 * Kết quả upload tài liệu thương hiệu.
 */
export interface DocumentUploadResponse {
  documentIds: string[]
}

/**
 * Payload tạo mới bản nháp thương hiệu.
 */
export interface CreateBrandDraftRequest {
  name: string
  logoUrl?: string | null
  description?: string | null
}

/**
 * Payload cập nhật thông tin cơ bản của bản nháp.
 */
export interface UpdateBrandDraftRequest {
  name: string
  description?: string | null
}

/**
 * Payload tạo mới một nhóm tài liệu theo loại.
 */
export interface UploadBrandDocumentRequest {
  newFiles?: File[]
  note?: string
}

/**
 * Payload cập nhật một nhóm tài liệu theo loại.
 */
export interface UpdateBrandDocumentRequest {
  newFiles?: File[]
  retainedIds?: string[]
  deletedIds?: string[]
  note?: string
}

/**
 * Dữ liệu bước thông tin cơ bản trong form onboarding.
 */
export interface BrandBasicInfoValues {
  name: string
  description?: string
}

/**
 * Dữ liệu bước upload logo trong form onboarding.
 */
export interface BrandLogoValues {
  logoFile: File | null
  logoPreviewUrl: string | null
}

/**
 * Dữ liệu một loại tài liệu trong form.
 */
export interface DocumentUploadItem {
  files: File[]
  previewUrls: string[]
  existingFiles: VerificationMediaDto[]
  deletedFileIds: string[]
  note: string
  isSaved?: boolean
  hasPersistedDocument?: boolean
}

/**
 * Dữ liệu tổng hợp cho bước tài liệu pháp lý.
 */
export interface AllDocumentsFormValues {
  businessLicense: DocumentUploadItem | null
  filmLicense: DocumentUploadItem | null
  trademarkCertificate: DocumentUploadItem | null
}
