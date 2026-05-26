import { apiClient } from '@/lib/axios'
import type { ApiResponse } from '@/types/shared/api.types'
import type {
  GetPublicCinemasParams,
  CinemaPublicSummaryResponse,
  CinemaKybCreateRequest,
  CinemaKybCreateResponse,
  CinemaKybUpdateRequest,
  CinemaKybUpdateResponse,
  CinemaKybSubmitResponse,
  CinemaKybOwnerDetailResponse,
  CinemaDocKybUploadResponse,
  CinemaDocKybUpdateResponse,
  CinemaReviewSummaryResponse,
  CinemaDocumentType
} from '@/types/cinema/cinema.dto'

// ─── Public Endpoints ─────────────────────────────────────────────────────────

/**
 * Lấy danh sách rạp public theo tọa độ để backend xác định tỉnh thành.
 * @param params - Tham số bao gồm lat và lng.
 * @returns Danh sách rạp public cùng tỉnh với tọa độ đã cho.
 */
export async function getPublicCinemas({
  lat,
  lng
}: GetPublicCinemasParams): Promise<CinemaPublicSummaryResponse[]> {
  const res = await apiClient.get<ApiResponse<CinemaPublicSummaryResponse[]>>(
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
 * @param logoFile - File logo (tùy chọn).
 * @returns Thông tin của rạp vừa được tạo.
 */
export async function createCinemaDraft(
  brandId: string,
  request: CinemaKybCreateRequest,
  logoFile?: File | null
): Promise<CinemaKybCreateResponse> {
  const formData = new FormData()
  formData.append('name', request.name)
  formData.append('address', request.address)
  formData.append('provinceName', request.provinceName)
  formData.append('lat', String(request.lat))
  formData.append('lng', String(request.lng))
  if (request.sameAsBrand != null)
    formData.append('sameAsBrand', String(request.sameAsBrand))
  if (request.description != null)
    formData.append('description', request.description)
  if (request.hotline != null) formData.append('hotline', request.hotline)
  if (logoFile) formData.append('logo', logoFile)

  const res = await apiClient.post<ApiResponse<CinemaKybCreateResponse>>(
    `/cinemas/kyb/${brandId}/draft`,
    formData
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
  request: CinemaKybUpdateRequest
): Promise<CinemaKybUpdateResponse> {
  const res = await apiClient.patch<ApiResponse<CinemaKybUpdateResponse>>(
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
  note?: string,
  documentNumber?: string,
  legalRepresentativeName?: string,
  issueDate?: string,
  expiryDate?: string
): Promise<CinemaDocKybUploadResponse> {
  const formData = new FormData()
  files.forEach((file) => formData.append('new_files', file))
  if (note) formData.append('note', note)
  if (documentNumber) formData.append('documentNumber', documentNumber)
  if (legalRepresentativeName)
    formData.append('legalRepresentativeName', legalRepresentativeName)
  if (issueDate) formData.append('issueDate', issueDate)
  if (expiryDate) formData.append('expiryDate', expiryDate)

  const res = await apiClient.post<ApiResponse<CinemaDocKybUploadResponse>>(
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
 * @param documentNumber - Số tài liệu (tùy chọn).
 * @param legalRepresentativeName - Người đại diện pháp luật (tùy chọn).
 * @param issueDate - Ngày cấp (tùy chọn).
 * @param expiryDate - Ngày hết hạn (tùy chọn).
 * @returns Thông tin về tài liệu đã được cập nhật, hoặc null nếu đã xóa hết.
 */
export async function updateCinemaDocument(
  cinemaId: string,
  documentType: CinemaDocumentType,
  newFiles?: File[],
  retainedIds?: string[],
  deletedIds?: string[],
  note?: string,
  documentNumber?: string,
  legalRepresentativeName?: string,
  issueDate?: string,
  expiryDate?: string
): Promise<CinemaDocKybUpdateResponse | null> {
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
  if (documentNumber !== undefined)
    formData.append('documentNumber', documentNumber)
  if (legalRepresentativeName !== undefined)
    formData.append('legalRepresentativeName', legalRepresentativeName)
  if (issueDate !== undefined) formData.append('issueDate', issueDate ?? '')
  if (expiryDate !== undefined) formData.append('expiryDate', expiryDate ?? '')

  const res = await apiClient.patch<
    ApiResponse<CinemaDocKybUpdateResponse | null>
  >(`/cinemas/kyb/${cinemaId}/documents/${documentType}`, formData)
  return res.data.data!
}

/**
 * Nộp hồ sơ Cinema để chờ phê duyệt.
 * @param cinemaId - ID của rạp cần nộp hồ sơ.
 * @returns Thông tin của rạp sau khi được nộp hồ sơ.
 */
export async function submitCinema(
  cinemaId: string
): Promise<CinemaKybSubmitResponse> {
  const res = await apiClient.post<ApiResponse<CinemaKybSubmitResponse>>(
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
): Promise<CinemaReviewSummaryResponse[]> {
  const res = await apiClient.get<ApiResponse<CinemaReviewSummaryResponse[]>>(
    `/cinemas/kyb/${brandId}/cinemas`
  )
  return res.data.data!
}

/**
 * Lấy chi tiết hồ sơ rạp để tiếp tục đăng ký.
 * @param cinemaId - ID của rạp.
 * @returns Chi tiết rạp bao gồm documents.
 */
export async function getCinemaKybDetail(
  cinemaId: string
): Promise<CinemaKybOwnerDetailResponse> {
  const res = await apiClient.get<ApiResponse<CinemaKybOwnerDetailResponse>>(
    `/cinemas/kyb/${cinemaId}/detail`
  )
  return res.data.data!
}
