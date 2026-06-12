import type { DocumentUploadItem } from '@/types/brand/brand.form'

export type { DocumentUploadItem }

/**
 * Thông tin cơ bản của rạp (không bao gồm các trường xử lý logo).
 */
export interface CinemaBasicInfoCoreValues {
  name: string
  address: string
  provinceName: string
  lat: number
  lng: number
  hotline: string
  description: string
  hasExistingLogo?: boolean
}

/**
 * Dữ liệu form đầy đủ bước thông tin cơ bản của rạp, bao gồm thêm các trường xử lý logo.
 */
export interface CinemaBasicInfoValues extends CinemaBasicInfoCoreValues {
  sameAsBrand: boolean
  removeLogo?: boolean
  logoFile: File | null
}

/**
 * Dữ liệu form cho phần tài liệu pháp lý Cinema.
 */
export interface CinemaDocumentsFormValues {
  branchBusinessCertificate: DocumentUploadItem
  fireSafetyCertificate: DocumentUploadItem
  foodSafetyLicense: DocumentUploadItem
  premisesLeaseContract: DocumentUploadItem
  cinemaLocationLicense: DocumentUploadItem
}

/**
 * Dữ liệu preview tổng hợp cho quy trình onboarding Cinema.
 */
export interface CinemaPreviewData {
  cinemaId: string
  cinemaBasicInfo: CinemaBasicInfoCoreValues
  documents: CinemaDocumentsFormValues
}
