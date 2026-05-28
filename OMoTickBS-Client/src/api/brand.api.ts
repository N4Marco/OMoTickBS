import { apiClient } from '@/lib/axios'
import type { ApiResponse } from '@/types/shared/api.types'
import type {
  BrandKybCreateRequest,
  BrandKybUpdateRequest,
  BrandKybCreateResponse,
  BrandKybUpdateResponse,
  BrandKybOwnerResponse,
  BrandKybSubmitResponse,
  BrandDocKybUploadResponse,
  BrandDocKybUpdateResponse,
  CheckNameResponse,
  BrandDocumentType,
  BrandDocumentUploadRequest,
  BrandDocumentUpdateRequest
} from '@/types/brand/brand.dto'

/**
 * Kiểm tra tên thương hiệu có bị trùng lặp hay không.
 * @param {string} name - Tên thương hiệu cần kiểm tra.
 * @param {string | null} [brandId] - ID của brand hiện tại nếu đang ở chế độ chỉnh sửa.
 * @returns {Promise<CheckNameResponse>} Kết quả kiểm tra từ server.
 */
export async function checkBrandName(
  name: string,
  brandId?: string | null
): Promise<CheckNameResponse> {
  const res = await apiClient.get<ApiResponse<CheckNameResponse>>(
    '/brands/kyb/check-name',
    { params: { name, brandId } }
  )
  return res.data.data!
}

/**
 * Tạo mới một bản nháp hồ sơ thương hiệu.
 * @param {BrandKybCreateRequest} data - Thông tin cơ bản của thương hiệu.
 * @param {File} logoFile - File logo (kèm multipart).
 * @returns {Promise<BrandKybCreateResponse>} Thông tin hồ sơ vừa được tạo.
 */
export async function createBrandDraft(
  data: BrandKybCreateRequest,
  logoFile?: File | null
): Promise<BrandKybCreateResponse> {
  const formData = new FormData()
  formData.append('name', data.name)
  if (data.description != null) formData.append('description', data.description)
  if (data.hotline != null) formData.append('hotline', data.hotline)
  if (logoFile) formData.append('logo', logoFile)

  const res = await apiClient.post<ApiResponse<BrandKybCreateResponse>>(
    '/brands/kyb/draft',
    formData
  )
  return res.data.data!
}

/**
 * Cập nhật thông tin bản nháp thương hiệu (bao gồm logo nếu có).
 * @param {string} brandId - ID của thương hiệu cần cập nhật.
 * @param {BrandKybUpdateRequest} data - Dữ liệu cập nhật.
 * @param {File | null} [logoFile] - File logo mới, hoặc null để xóa logo.
 * @returns {Promise<BrandKybUpdateResponse>} Thông tin thương hiệu sau khi cập nhật.
 */
export async function updateBrandDraft(
  brandId: string,
  data: BrandKybUpdateRequest,
  logoFile?: File | null
): Promise<BrandKybUpdateResponse> {
  const formData = new FormData()
  if (data.name !== undefined && data.name !== null)
    formData.append('name', data.name)
  if (data.description !== undefined && data.description !== null)
    formData.append('description', data.description)
  if (data.hotline !== undefined && data.hotline !== null)
    formData.append('hotline', data.hotline)
  if (logoFile) {
    formData.append('logo', logoFile)
  } else if (data.removeLogo) {
    formData.append('removeLogo', 'true')
  }

  const res = await apiClient.patch<ApiResponse<BrandKybUpdateResponse>>(
    `/brands/kyb/${brandId}/draft`,
    formData
  )
  return res.data.data!
}

/**
 * Tạo mới tài liệu pháp lý cho đúng một loại document.
 * @param {string} brandId - ID của thương hiệu.
 * @param {BrandDocumentType} documentType - Loại tài liệu cần tạo mới.
 * @param {BrandDocumentUploadRequest} dto - Dữ liệu tài liệu tải lên.
 * @returns {Promise<BrandDocKybUploadResponse>} Thông tin tài liệu sau khi lưu.
 */
export async function uploadBrandDocument(
  brandId: string,
  documentType: BrandDocumentType,
  dto: BrandDocumentUploadRequest
): Promise<BrandDocKybUploadResponse> {
  const formData = new FormData()
  dto.newFiles.forEach((file) => formData.append('new_files', file))
  if (dto.note) formData.append('note', dto.note)
  if (dto.documentNumber) formData.append('documentNumber', dto.documentNumber)
  if (dto.legalRepresentativeName)
    formData.append('legalRepresentativeName', dto.legalRepresentativeName)
  if (dto.issueDate) formData.append('issueDate', dto.issueDate)
  if (dto.expiryDate) formData.append('expiryDate', dto.expiryDate)

  const res = await apiClient.post<ApiResponse<BrandDocKybUploadResponse>>(
    `/brands/kyb/${brandId}/documents/${documentType}`,
    formData
  )
  return res.data.data!
}

/**
 * Cập nhật tài liệu pháp lý cho đúng một loại document.
 * @param {string} brandId - ID của thương hiệu.
 * @param {BrandDocumentType} documentType - Loại tài liệu cần cập nhật.
 * @param {BrandDocumentUpdateRequest} dto - Dữ liệu tài liệu cập nhật.
 * @returns {Promise<BrandDocKybUpdateResponse | null>} Thông tin tài liệu sau khi lưu, hoặc null nếu đã xóa hết.
 */
export async function updateBrandDocument(
  brandId: string,
  documentType: BrandDocumentType,
  dto: BrandDocumentUpdateRequest
): Promise<BrandDocKybUpdateResponse | null> {
  const formData = new FormData()
  dto.newFiles?.forEach((file) => formData.append('new_files', file))
  dto.retainedIds?.forEach((id) => formData.append('retained_ids', id))
  dto.deletedIds?.forEach((id) => formData.append('deleted_ids', id))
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
    ApiResponse<BrandDocKybUpdateResponse | null>
  >(`/brands/kyb/${brandId}/documents/${documentType}`, formData)
  return res.data.data ?? null
}

/**
 * Gửi hồ sơ thương hiệu để phê duyệt chính thức.
 * @param {string} brandId - ID của thương hiệu.
 * @returns {Promise<BrandKybSubmitResponse>} Thông tin hồ sơ sau khi gửi.
 */
export async function submitBrand(
  brandId: string
): Promise<BrandKybSubmitResponse> {
  const res = await apiClient.post<ApiResponse<BrandKybSubmitResponse>>(
    `/brands/kyb/${brandId}/submit`
  )
  return res.data.data!
}

/**
 * Lấy hồ sơ Brand của người dùng hiện tại.
 * @returns {Promise<BrandKybOwnerResponse | null>} Thông tin chi tiết thương hiệu hoặc null nếu chưa có.
 */
export async function getMyBrand(): Promise<BrandKybOwnerResponse | null> {
  const res = await apiClient.get<ApiResponse<BrandKybOwnerResponse | null>>(
    '/brands/kyb/my-brand'
  )
  return res.data.data ?? null
}
