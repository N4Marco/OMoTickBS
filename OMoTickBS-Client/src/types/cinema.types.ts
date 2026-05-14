/**
 * Dữ liệu rạp chiếu phim công khai trả về từ backend.
 */
export interface PublicCinemaResponse {
  cinemaId: string
  name: string
  address: string
  provinceName: string
  lat: number
  longitude: number
  logo: string | null
}

/**
 * Tham số tọa độ để lấy danh sách rạp gần vị trí hiện tại.
 */
export interface GetPublicCinemasParams {
  lat: number
  lng: number
}

// ─── KYB / Onboarding Types ──────────────────────────────────────────────────

export type CinemaStatus = 'DRAFT' | 'PENDING' | 'ACTIVE'

export type CinemaDocumentType =
  | 'BRANCH_BUSINESS_CERTIFICATE'
  | 'FIRE_SAFETY_CERTIFICATE'
  | 'FOOD_SAFETY_LICENSE'
  | 'PREMISES_LEASE_CONTRACT'
  | 'CINEMA_LOCATION_LICENSE'

import type { VerificationMediaDto, VerificationStatus } from './brand.types'

/**
 * DTO chi tiết của một tài liệu pháp lý Cinema — map từ CinemaDocumentDto.java
 * Fields: id, documentType, documentNote, verificationStatus, fileUrls
 */
export interface CinemaDocumentDto {
  id: string
  documentType: CinemaDocumentType
  documentNote: string | null
  verificationStatus: VerificationStatus
  fileUrls: VerificationMediaDto[]
}

/**
 * Kết quả trả về sau khi tạo Cinema draft — map từ CreateCinemaResponse.java
 */
export interface CreateCinemaResponse {
  cinemaId: string
  name: string
  status: CinemaStatus
  isPrimary: boolean
}

/**
 * Kết quả trả về đầy đủ sau update/submit Cinema — map từ CinemaResponse.java
 */
export interface CinemaResponse {
  cinemaId: string
  name: string
  address: string
  provinceName: string
  lat: number
  longitude: number
  logo: string | null
  status: CinemaStatus
  isPrimary: boolean
  submittedAt: string | null
  createdAt: string
}

/**
 * Payload tạo mới Cinema draft — map từ CreateCinemaRequest.java
 */
export interface CreateCinemaRequest {
  name: string
  address: string
  provinceName: string
  lat: number
  longitude: number
}

/**
 * Payload cập nhật thông tin Cinema — map từ UpdateCinemaRequest.java
 */
export interface UpdateCinemaRequest {
  name: string
  address: string
  provinceName: string
  lat: number
  longitude: number
}

// ─── Form / UI Types ─────────────────────────────────────────────────────────

export interface CinemaBasicInfoValues {
  name: string
  address: string
  provinceName: string
  lat: number
  longitude: number
}

import type { DocumentUploadItem } from './brand.types'

export interface CinemaDocumentsFormValues {
  branchBusinessCertificate: DocumentUploadItem | null
  fireSafetyCertificate: DocumentUploadItem | null
  foodSafetyLicense: DocumentUploadItem | null
  premisesLeaseContract: DocumentUploadItem | null
  cinemaLocationLicense: DocumentUploadItem | null
}
