import type { DocumentUploadItem } from '@/types/brand/brand.form'

/**
 * Dữ liệu form cho quy trình onboarding Cinema — bước thông tin cơ bản.
 */
export interface CinemaBasicInfoValues {
  name: string
  address: string
  provinceName: string
  lat: number
  lng: number
  hotline: string
  description: string
  sameAsBrand: boolean
  removeLogo?: boolean
  logoFile: File | null
  hasExistingLogo?: boolean
}

/**
 * Tập con của CinemaBasicInfoValues không bao gồm các trường logo.
 */
export type CinemaBasicInfoCoreValues = Omit<
  CinemaBasicInfoValues,
  'sameAsBrand' | 'logoFile' | 'removeLogo'
>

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
 * Dữ liệu form tổng hợp cho toàn bộ quy trình onboarding Cinema.
 */
export interface CinemaOnboardingFormData {
  basicInfo: CinemaBasicInfoCoreValues
  documents: CinemaDocumentsFormValues
}

/**
 * Dữ liệu preview tổng hợp cho quy trình onboarding Cinema.
 */
export interface CinemaPreviewData {
  cinemaId: string
  cinemaBasicInfo: CinemaBasicInfoCoreValues
  documents: CinemaDocumentsFormValues
}
