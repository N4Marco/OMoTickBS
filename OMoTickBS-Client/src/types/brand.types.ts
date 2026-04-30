export type BrandStatus = 'DRAFT' | 'PENDING' | 'ACTIVE'

export type BrandDocumentType =
  | 'BUSINESS_REGISTRATION_CERTIFICATE'
  | 'FILM_SCREENING_LICENSE'
  | 'TRADEMARK_CERTIFICATE'

export type VerificationStatus = 'DRAFT' | 'PENDING' | 'APPROVED'

// ─── Response types (Kết quả trả về từ Backend) ──────────────────────────────

export interface BrandSummaryResponse {
  brandId: string
  name: string
  status: BrandStatus
  createdAt: string
  hasLogo: boolean
  documentCount: number
}

export interface BrandResponse {
  brandId: string
  name: string
  logoUrl: string | null
  description: string | null
  status: BrandStatus
  createdAt: string
  documents?: BrandDocumentDto[] | null
}

export interface CheckNameResponse {
  exists: boolean
}

export interface DocumentUploadResponse {
  documentIds: string[]
}

export interface BrandDocumentDto {
  id: string
  documentType: BrandDocumentType
  documentNote: string | null
  verificationStatus: VerificationStatus
  fileUrls: string[]
}

// ─── Request types (Dữ liệu gửi lên Backend) ─────────────────────────────────

export interface CreateBrandDraftRequest {
  name: string
  logoUrl?: string | null
  description?: string | null
}

// ─── Form data (Dữ liệu sử dụng trong các Bước Form) ─────────────────────────

export interface BrandBasicInfoValues {
  name: string
  description?: string
}

export interface BrandLogoValues {
  logoFile: File | null
  logoPreviewUrl: string | null
}

export interface DocumentUploadItem {
  files: File[]
  previewUrls: string[]
  existingFileUrls: string[]
  note: string
  isSaved?: boolean
  hasPersistedDocument?: boolean
}

export interface AllDocumentsFormValues {
  businessLicense: DocumentUploadItem | null
  filmLicense: DocumentUploadItem | null
  trademarkCertificate: DocumentUploadItem | null
}
