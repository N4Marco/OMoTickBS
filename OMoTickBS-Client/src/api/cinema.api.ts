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
 */
export async function getPublicCinemas({
  lat,
  lng
}: GetPublicCinemasParams): Promise<ApiResponse<PublicCinemaResponse[]>> {
  return apiClient
    .get<ApiResponse<PublicCinemaResponse[]>>('/cinemas', {
      params: { lat, lng }
    })
    .then((response) => response.data)
}

// ─── KYB Endpoints ───────────────────────────────────────────────────────────

/**
 * Tạo mới hồ sơ rạp (Cinema Draft) cho một brand.
 * POST /api/v1/cinemas/kyb/{brandId}/draft
 */
export async function createCinemaDraft(
  brandId: string,
  request: CreateCinemaRequest
): Promise<CreateCinemaResponse> {
  return apiClient
    .post<ApiResponse<CreateCinemaResponse>>(`/cinemas/kyb/${brandId}/draft`, request)
    .then((res) => res.data.data)
}

/**
 * Cập nhật thông tin cơ bản cho rạp.
 * PATCH /api/v1/cinemas/kyb/{cinemaId}/draft
 */
export async function updateCinemaDraft(
  cinemaId: string,
  request: UpdateCinemaRequest
): Promise<CinemaResponse> {
  return apiClient
    .patch<ApiResponse<CinemaResponse>>(`/cinemas/kyb/${cinemaId}/draft`, request)
    .then((res) => res.data.data)
}

/**
 * Tải lên tài liệu mới cho Cinema (lần đầu cho loại đó).
 * POST /api/v1/cinemas/kyb/{cinemaId}/documents/{documentType}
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

  return apiClient
    .post<ApiResponse<DocumentUploadResponse>>(
      `/cinemas/kyb/${cinemaId}/documents/${documentType}`,
      formData
    )
    .then((res) => res.data.data)
}

/**
 * Cập nhật tài liệu Cinema (3-flow: new/retained/deleted).
 * PATCH /api/v1/cinemas/kyb/{cinemaId}/documents/{documentType}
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

  return apiClient
    .patch<ApiResponse<DocumentUploadResponse>>(
      `/cinemas/kyb/${cinemaId}/documents/${documentType}`,
      formData
    )
    .then((res) => res.data.data)
}

/**
 * Nộp hồ sơ Cinema để chờ phê duyệt.
 * POST /api/v1/cinemas/kyb/{cinemaId}/submit
 */
export async function submitCinema(cinemaId: string): Promise<CinemaResponse> {
  return apiClient
    .post<ApiResponse<CinemaResponse>>(`/cinemas/kyb/${cinemaId}/submit`)
    .then((res) => res.data.data)
}

/**
 * Lấy danh sách tất cả rạp của một brand.
 * GET /api/v1/cinemas/kyb/{brandId}/cinemas
 */
export async function getCinemasByBrand(brandId: string): Promise<CinemaResponse[]> {
  return apiClient
    .get<ApiResponse<CinemaResponse[]>>(`/cinemas/kyb/${brandId}/cinemas`)
    .then((res) => res.data.data)
}
