import type { VerificationMediaDto } from '@/types/shared/enums'

/**
 * Dữ liệu một loại tài liệu trong form upload (UI state, không phải API DTO).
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
 * Dữ liệu bước thông tin cơ bản trong form onboarding brand.
 */
export interface BrandBasicInfoValues {
  name: string
  description?: string
}

/**
 * Dữ liệu bước upload logo trong form onboarding brand.
 */
export interface BrandLogoValues {
  logoFile: File | null
  logoPreviewUrl: string | null
}

/**
 * Dữ liệu tổng hợp cho bước tài liệu pháp lý (brand onboarding).
 */
export interface AllDocumentsFormValues {
  businessLicense: DocumentUploadItem | null
  filmLicense: DocumentUploadItem | null
  trademarkCertificate: DocumentUploadItem | null
}
