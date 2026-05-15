import { apiClient } from '@/lib/axios'
import type { ApiResponse } from '@/types/api.types'
import type {
  GetPublicCinemasParams,
  PublicCinemaResponse,
  CreateCinemaRequest,
  CreateCinemaResponse,
  UpdateCinemaRequest,
  CinemaResponse,
  CinemaDocumentType
} from '@/types/cinema.types'
import type { DocumentUploadResponse } from '@/types/brand.types'

// ─── Public Endpoints ─────────────────────────────────────────────────────────

/**
 * Lấy danh sách rạp public theo tọa độ để backend xác định tỉnh thành.
 * @param params - Tham số bao gồm lat và lng.
 * @returns Danh sách rạp public cùng tỉnh với tọa độ đã cho.
 */
export async function getPublicCinemas({
  lat,
  lng
}: GetPublicCinemasParams): Promise<PublicCinemaResponse[]> {
  const res = await apiClient.get<ApiResponse<PublicCinemaResponse[]>>(
    '/cinemas',
    { params: { lat, lng } }
  )
  return res.data.data!
}

// ─── KYB Endpoints ───────────────────────────────────────────────────────────

/**
 * Tạo mới hồ sơ rạp (Cinema Draft) cho một brand.
 * @param brandId - ID của thương hiệu sở hữu rạp này.
 * @param request - Dữ liệu cần thiết để tạo rạp mới.
 * @returns Thông tin của rạp vừa được tạo.
 */
export async function createCinemaDraft(
  brandId: string,
  request: CreateCinemaRequest
): Promise<CreateCinemaResponse> {
  const res = await apiClient.post<ApiResponse<CreateCinemaResponse>>(
    `/cinemas/kyb/${brandId}/draft`,
    request
  )
  return res.data.data!
}

/**
 * Cập nhật thông tin cơ bản cho rạp.
 * @param cinemaId - ID của rạp cần cập nhật.
 * @param request - Dữ liệu cập nhật.
 * @returns Thông tin của rạp sau khi được cập nhật.
 */
export async function updateCinemaDraft(
  cinemaId: string,
  request: UpdateCinemaRequest
): Promise<CinemaResponse> {
  const res = await apiClient.patch<ApiResponse<CinemaResponse>>(
    `/cinemas/kyb/${cinemaId}/draft`,
    request
  )
  return res.data.data!
}

/**
 * Tải lên tài liệu mới cho Cinema (lần đầu cho loại đó).
 * @param cinemaId - ID của rạp cần tải lên tài liệu.
 * @param documentType - Loại tài liệu cần tải lên.
 * @param files - Các tệp tin cần tải lên.
 * @param note - Ghi chú (tùy chọn).
 * @returns Thông tin về tài liệu đã được tải lên.
 */
export async function uploadCinemaDocuments(
  cinemaId: string,
  documentType: CinemaDocumentType,
  files: File[],
  note?: string
): Promise<DocumentUploadResponse> {
  const formData = new FormData()
  files.forEach((file) => formData.append('new_files', file))
  if (note) formData.append('note', note)

  const res = await apiClient.post<ApiResponse<DocumentUploadResponse>>(
    `/cinemas/kyb/${cinemaId}/documents/${documentType}`,
    formData
  )
  return res.data.data!
}

/**
 * Cập nhật tài liệu Cinema.
 * @param cinemaId - ID của rạp cần cập nhật tài liệu.
 * @param documentType - Loại tài liệu cần cập nhật.
 * @param newFiles - Các tệp tin mới (tùy chọn).
 * @param retainedIds - ID của các tệp tin giữ lại (tùy chọn).
 * @param deletedIds - ID của các tệp tin bị xóa (tùy chọn).
 * @param note - Ghi chú (tùy chọn).
 * @returns Thông tin về tài liệu đã được cập nhật.
 */
export async function updateCinemaDocument(
  cinemaId: string,
  documentType: CinemaDocumentType,
  newFiles?: File[],
  retainedIds?: string[],
  deletedIds?: string[],
  note?: string
): Promise<DocumentUploadResponse> {
  const formData = new FormData()

  if (newFiles && newFiles.length > 0) {
    newFiles.forEach((file) => formData.append('new_files', file))
  }
  if (retainedIds && retainedIds.length > 0) {
    retainedIds.forEach((id) => formData.append('retained_ids', id))
  }
  if (deletedIds && deletedIds.length > 0) {
    deletedIds.forEach((id) => formData.append('deleted_ids', id))
  }
  if (note) {
    formData.append('note', note)
  }

  const res = await apiClient.patch<ApiResponse<DocumentUploadResponse>>(
    `/cinemas/kyb/${cinemaId}/documents/${documentType}`,
    formData
  )
  return res.data.data!
}

/**
 * Nộp hồ sơ Cinema để chờ phê duyệt.
 * @param cinemaId - ID của rạp cần nộp hồ sơ.
 * @returns Thông tin của rạp sau khi được nộp hồ sơ.
 */
export async function submitCinema(cinemaId: string): Promise<CinemaResponse> {
  const res = await apiClient.post<ApiResponse<CinemaResponse>>(
    `/cinemas/kyb/${cinemaId}/submit`
  )
  return res.data.data!
}

/**
 * Lấy danh sách tất cả rạp của một brand.
 * @param brandId - ID của thương hiệu.
 * @returns Danh sách rạp thuộc thương hiệu đó.
 */
export async function getCinemasByBrand(
  brandId: string
): Promise<CinemaResponse[]> {
  const res = await apiClient.get<ApiResponse<CinemaResponse[]>>(
    `/cinemas/kyb/${brandId}/cinemas`
  )
  return res.data.data!
}
