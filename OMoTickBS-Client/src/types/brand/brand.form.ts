import type { VerificationMediaDto } from '@/types/shared/enums'

/**
 * Dữ liệu một loại tài liệu trong form upload.
 */
export interface DocumentUploadItem {
  files: File[]
  existingFiles: VerificationMediaDto[]
  deletedFileIds: string[]
  note: string
  documentNumber?: string
  legalRepresentativeName?: string
  issueDate?: string
  expiryDate?: string
}

/**
 * Dữ liệu bước thông tin cơ bản trong form onboarding brand.
 */
export interface BrandBasicInfoValues {
  name: string
  description?: string
  hotline?: string
  logo?: File | null
  removeLogo?: boolean | null
}

/**
 * Dữ liệu tổng hợp cho bước tài liệu pháp lý (brand onboarding).
 */
export interface AllDocumentsFormValues {
  businessLicense: DocumentUploadItem
  filmLicense: DocumentUploadItem
  trademarkCertificate: DocumentUploadItem
}
