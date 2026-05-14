import { apiClient } from '@/lib/axios'
import type { ApiResponse } from '@/types/api.types'
import type {
  BrandResponse,
  CheckNameResponse,
  CreateBrandDraftRequest,
  DocumentUploadResponse,
  UpdateBrandDraftRequest,
  UploadBrandDocumentRequest,
  UpdateBrandDocumentRequest
} from '@/types/brand.types'
import type { BrandDocumentType } from '@/types/brand.types'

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
 * Tạo mới một bản nháp hồ sơ thương hiệu (Bước 1).
 * @param {CreateBrandDraftRequest} data - Thông tin cơ bản của thương hiệu.
 * @returns {Promise<BrandResponse>} Thông tin hồ sơ vừa được tạo.
 */
export async function createBrandDraft(
  data: CreateBrandDraftRequest
): Promise<BrandResponse> {
  const res = await apiClient.post<ApiResponse<BrandResponse>>(
    '/brands/kyb/draft',
    data
  )
  return res.data.data!
}

/**
 * Cập nhật thông tin cơ bản của bản nháp thương hiệu.
 * @param {string} brandId - ID của thương hiệu cần cập nhật.
 * @param {UpdateBrandDraftRequest} data - Dữ liệu cập nhật bao gồm tên và mô tả.
 * @returns {Promise<BrandResponse>} Thông tin thương hiệu sau khi cập nhật.
 */
export async function updateBrandDraft(
  brandId: string,
  data: UpdateBrandDraftRequest
): Promise<BrandResponse> {
  const formData = new FormData()
  formData.append('name', data.name)
  if (data.description != null) {
    formData.append('description', data.description)
  }

  const res = await apiClient.patch<ApiResponse<BrandResponse>>(
    `/brands/kyb/${brandId}/draft`,
    formData
  )
  return res.data.data!
}

/**
 * Cập nhật hoặc xóa logo của thương hiệu.
 * @param {string} brandId - ID của thương hiệu.
 * @param {File | null} logoFile - Tệp tin logo mới, hoặc null nếu muốn xóa logo hiện tại.
 * @returns {Promise<BrandResponse>} Thông tin thương hiệu sau khi cập nhật.
 */
export async function updateBrandWithLogo(
  brandId: string,
  logoFile: File | null
): Promise<BrandResponse> {
  const formData = new FormData()
  if (logoFile) {
    formData.append('logo', logoFile)
  } else {
    // Nếu gửi null, báo hiệu cho server xóa logo cũ
    formData.append('removeLogo', 'true')
  }

  const res = await apiClient.patch<ApiResponse<BrandResponse>>(
    `/brands/kyb/${brandId}/draft`,
    formData
  )
  return res.data.data!
}

/**
 * Tạo mới tài liệu pháp lý cho đúng một loại document bằng multipart/form-data.
 * Payload đại diện cho trạng thái tạo mới document type đó.
 * @param {string} brandId - ID của thương hiệu.
 * @param {BrandDocumentType} documentType - Loại tài liệu cần tạo mới.
 * @param {UploadBrandDocumentRequest} payload - Dữ liệu tài liệu gửi lên.
 * @returns {Promise<DocumentUploadResponse>} Danh sách ID tài liệu sau khi lưu.
 */
export async function uploadBrandDocument(
  brandId: string,
  documentType: BrandDocumentType,
  payload: UploadBrandDocumentRequest
): Promise<DocumentUploadResponse> {
  const formData = new FormData()

  payload.newFiles?.forEach((file) => {
    formData.append('new_files', file)
  })

  formData.append('note', payload.note ?? '')

  const res = await apiClient.post<ApiResponse<DocumentUploadResponse>>(
    `/brands/kyb/${brandId}/documents/${documentType}`,
    formData
  )
  return res.data.data!
}

/**
 * Cập nhật tài liệu pháp lý cho đúng một loại document bằng multipart/form-data.
 * Payload đại diện cho trạng thái cập nhật của document type đó.
 * @param {string} brandId - ID của thương hiệu.
 * @param {BrandDocumentType} documentType - Loại tài liệu cần cập nhật.
 * @param {UpdateBrandDocumentRequest} payload - Dữ liệu tài liệu gửi lên.
 * @returns {Promise<DocumentUploadResponse>} Danh sách ID tài liệu sau khi lưu.
 */
export async function updateBrandDocument(
  brandId: string,
  documentType: BrandDocumentType,
  payload: UpdateBrandDocumentRequest
): Promise<DocumentUploadResponse> {
  const formData = new FormData()

  payload.newFiles?.forEach((file) => {
    formData.append('new_files', file)
  })

  payload.retainedIds?.forEach((id) => {
    formData.append('retained_ids', id)
  })

  payload.deletedIds?.forEach((id) => {
    formData.append('deleted_ids', id)
  })

  formData.append('note', payload.note ?? '')

  const res = await apiClient.patch<ApiResponse<DocumentUploadResponse>>(
    `/brands/kyb/${brandId}/documents/${documentType}`,
    formData
  )
  return res.data.data!
}

/**
 * Gửi hồ sơ thương hiệu để phê duyệt chính thức (Bước cuối).
 * @param {string} brandId - ID của thương hiệu.
 * @returns {Promise<BrandResponse>} Thông tin hồ sơ sau khi gửi.
 */
export async function submitBrand(brandId: string): Promise<BrandResponse> {
  const res = await apiClient.post<ApiResponse<BrandResponse>>(
    `/brands/kyb/${brandId}/submit`
  )
  return res.data.data!
}

/**
 * Lấy hồ sơ Brand của người dùng hiện tại.
 * @returns {Promise<BrandResponse | null>} Thông tin chi tiết thương hiệu hoặc null nếu chưa có.
 */
export async function getMyBrand(): Promise<BrandResponse | null> {
  const res = await apiClient.get<ApiResponse<BrandResponse | null>>(
    '/brands/kyb/my-brand'
  )
  return res.data.data ?? null
}
