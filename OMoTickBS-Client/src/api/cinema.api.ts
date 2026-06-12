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
  CinemaKybOwnerSummaryDto,
  CinemaDocumentType,
  CinemaDocumentUploadRequest,
  CinemaDocumentUpdateRequest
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
 * @param sameAsBrand - Dùng logo thương hiệu thay vì upload logo riêng.
 * @param logoFile - File logo riêng cho rạp (chỉ dùng khi sameAsBrand = false).
 * @returns Thông tin của rạp vừa được tạo.
 */
export async function createCinemaDraft(
  brandId: string,
  request: CinemaKybCreateRequest,
  sameAsBrand: boolean = true,
  logoFile?: File
): Promise<CinemaKybCreateResponse> {
  const formData = new FormData()
  formData.append('name', request.name)
  formData.append('address', request.address)
  formData.append('provinceName', request.provinceName)
  formData.append('lat', String(request.lat))
  formData.append('lng', String(request.lng))
  formData.append('sameAsBrand', String(sameAsBrand))
  if (request.description != null)
    formData.append('description', request.description)
  if (request.hotline != null) formData.append('hotline', request.hotline)
  if (!sameAsBrand && logoFile) formData.append('logo', logoFile)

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
  const formData = new FormData()
  if (request.name !== undefined && request.name !== null)
    formData.append('name', request.name)
  if (request.description !== undefined && request.description !== null)
    formData.append('description', request.description)
  if (request.hotline !== undefined && request.hotline !== null)
    formData.append('hotline', request.hotline)
  if (request.address !== undefined && request.address !== null)
    formData.append('address', request.address)
  if (request.provinceName !== undefined && request.provinceName !== null)
    formData.append('provinceName', request.provinceName)
  if (request.lat !== undefined && request.lat !== null)
    formData.append('lat', String(request.lat))
  if (request.lng !== undefined && request.lng !== null)
    formData.append('lng', String(request.lng))
  if (request.sameAsBrand !== undefined && request.sameAsBrand !== null)
    formData.append('sameAsBrand', String(request.sameAsBrand))
  if (request.removeLogo !== undefined && request.removeLogo !== null)
    formData.append('removeLogo', String(request.removeLogo))
  if (request.logo) {
    formData.append('logo', request.logo)
  }

  const res = await apiClient.patch<ApiResponse<CinemaKybUpdateResponse>>(
    `/cinemas/kyb/${cinemaId}/draft`,
    formData
  )
  return res.data.data!
}

/**
 * Tải lên tài liệu mới cho Cinema (lần đầu cho loại đó).
 * @param cinemaId - ID của rạp cần tải lên tài liệu.
 * @param documentType - Loại tài liệu cần tải lên.
 * @param dto - Dữ liệu tài liệu tải lên.
 * @returns Thông tin về tài liệu đã được tải lên.
 */
export async function uploadCinemaDocuments(
  cinemaId: string,
  documentType: CinemaDocumentType,
  dto: CinemaDocumentUploadRequest
): Promise<CinemaDocKybUploadResponse> {
  const formData = new FormData()
  dto.files.forEach((file) => formData.append('newFiles', file))
  if (dto.note) formData.append('note', dto.note)
  if (dto.documentNumber) formData.append('documentNumber', dto.documentNumber)
  if (dto.legalRepresentativeName)
    formData.append('legalRepresentativeName', dto.legalRepresentativeName)
  if (dto.issueDate) formData.append('issueDate', dto.issueDate)
  if (dto.expiryDate) formData.append('expiryDate', dto.expiryDate)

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
 * @param dto - Dữ liệu tài liệu cập nhật.
 * @returns Thông tin về tài liệu đã được cập nhật, hoặc null nếu đã xóa hết.
 */
export async function updateCinemaDocument(
  cinemaId: string,
  documentType: CinemaDocumentType,
  dto: CinemaDocumentUpdateRequest
): Promise<CinemaDocKybUpdateResponse | null> {
  const formData = new FormData()

  if (dto.newFiles && dto.newFiles.length > 0) {
    dto.newFiles.forEach((file) => formData.append('newFiles', file))
  }
  if (dto.retainedIds && dto.retainedIds.length > 0) {
    dto.retainedIds.forEach((id) => formData.append('retainedIds', id))
  }
  if (dto.deletedIds && dto.deletedIds.length > 0) {
    dto.deletedIds.forEach((id) => formData.append('deletedIds', id))
  }
  if (dto.note !== undefined && dto.note !== null)
    formData.append('note', dto.note)
  if (dto.documentNumber !== undefined && dto.documentNumber !== null)
    formData.append('documentNumber', dto.documentNumber)
  if (
    dto.legalRepresentativeName !== undefined &&
    dto.legalRepresentativeName !== null
  )
    formData.append('legalRepresentativeName', dto.legalRepresentativeName)
  if (dto.issueDate !== undefined && dto.issueDate !== null)
    formData.append('issueDate', dto.issueDate)
  if (dto.expiryDate !== undefined && dto.expiryDate !== null)
    formData.append('expiryDate', dto.expiryDate)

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
): Promise<CinemaKybOwnerSummaryDto[]> {
  const res = await apiClient.get<ApiResponse<CinemaKybOwnerSummaryDto[]>>(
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
