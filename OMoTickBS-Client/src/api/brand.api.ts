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
  BrandDocumentType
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
  if (data.name != null) formData.append('name', data.name)
  if (data.description != null) formData.append('description', data.description)
  if (data.hotline != null) formData.append('hotline', data.hotline)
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
 * @param {File[]} newFiles - Các file cần tải lên.
 * @param {string} [note] - Ghi chú tùy chọn.
 * @returns {Promise<BrandDocKybUploadResponse>} Thông tin tài liệu sau khi lưu.
 */
export async function uploadBrandDocument(
  brandId: string,
  documentType: BrandDocumentType,
  newFiles: File[],
  note?: string,
  documentNumber?: string,
  legalRepresentativeName?: string,
  issueDate?: string,
  expiryDate?: string
): Promise<BrandDocKybUploadResponse> {
  const formData = new FormData()
  newFiles.forEach((file) => formData.append('new_files', file))
  formData.append('note', note ?? '')
  if (documentNumber) formData.append('documentNumber', documentNumber)
  if (legalRepresentativeName)
    formData.append('legalRepresentativeName', legalRepresentativeName)
  if (issueDate) formData.append('issueDate', issueDate)
  if (expiryDate) formData.append('expiryDate', expiryDate)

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
 * @param {File[]} [newFiles] - Các file mới cần tải lên.
 * @param {string[]} [retainedIds] - ID của các file giữ lại.
 * @param {string[]} [deletedIds] - ID của các file bị xóa.
 * @param {string} [note] - Ghi chú tùy chọn.
 * @param {string} [documentNumber] - Số tài liệu.
 * @param {string} [legalRepresentativeName] - Người đại diện pháp luật.
 * @param {string} [issueDate] - Ngày cấp.
 * @param {string} [expiryDate] - Ngày hết hạn.
 * @returns {Promise<BrandDocKybUpdateResponse | null>} Thông tin tài liệu sau khi lưu, hoặc null nếu đã xóa hết.
 */
export async function updateBrandDocument(
  brandId: string,
  documentType: BrandDocumentType,
  newFiles?: File[],
  retainedIds?: string[],
  deletedIds?: string[],
  note?: string,
  documentNumber?: string,
  legalRepresentativeName?: string,
  issueDate?: string,
  expiryDate?: string
): Promise<BrandDocKybUpdateResponse | null> {
  const formData = new FormData()
  newFiles?.forEach((file) => formData.append('new_files', file))
  retainedIds?.forEach((id) => formData.append('retained_ids', id))
  deletedIds?.forEach((id) => formData.append('deleted_ids', id))
  formData.append('note', note ?? '')
  if (documentNumber !== undefined)
    formData.append('documentNumber', documentNumber)
  if (legalRepresentativeName !== undefined)
    formData.append('legalRepresentativeName', legalRepresentativeName)
  if (issueDate !== undefined) formData.append('issueDate', issueDate ?? '')
  if (expiryDate !== undefined) formData.append('expiryDate', expiryDate ?? '')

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
