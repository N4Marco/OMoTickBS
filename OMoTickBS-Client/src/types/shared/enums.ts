/**
 * Trạng thái xác minh của một tài liệu.
 */
export type VerificationStatus = 'DRAFT' | 'PENDING' | 'VERIFIED'

/**
 * Loại phương tiện xác thực.
 */
export type MediaType = 'IMAGE' | 'PDF'

/**
 * DTO cho một file media xác thực (ảnh/PDF).
 */
export interface VerificationMediaDto {
  id: string
  fileUrl: string
  fileType: MediaType
}
