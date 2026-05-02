import { apiClient } from '@/lib/axios'
import type { ApiResponse, PaginatedResponse } from '@/types/api.types'
import type {
  BrandResponse,
  BrandSummaryResponse,
  CheckNameResponse,
  CreateBrandDraftRequest,
  DocumentUploadResponse,
  BrandStatus,
  UpdateBrandDraftRequest,
  UploadBrandDocumentRequest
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
    '/brands/check-name',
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
    '/brands/draft',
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
    `/brands/${brandId}`,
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
    `/brands/${brandId}`,
    formData
  )
  return res.data.data!
}

/**
 * Cập nhật tài liệu pháp lý cho đúng một loại document bằng multipart/form-data.
 * Payload đại diện cho trạng thái cuối của document type đó.
 * @param {string} brandId - ID của thương hiệu.
 * @param {BrandDocumentType} documentType - Loại tài liệu cần cập nhật.
 * @param {UploadBrandDocumentRequest} payload - Dữ liệu tài liệu gửi lên.
 * @returns {Promise<DocumentUploadResponse>} Danh sách ID tài liệu sau khi lưu.
 */
export async function uploadBrandDocument(
  brandId: string,
  documentType: BrandDocumentType,
  payload: UploadBrandDocumentRequest
): Promise<DocumentUploadResponse> {
  const formData = new FormData()

  payload.files?.forEach((file) => {
    formData.append('files', file)
  })

  payload.existingFileUrls?.forEach((url) => {
    formData.append('existingFileUrls', url)
  })

  formData.append('note', payload.note ?? '')

  const res = await apiClient.post<ApiResponse<DocumentUploadResponse>>(
    `/brands/${brandId}/documents/${documentType}`,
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
    `/brands/${brandId}/submit`
  )
  return res.data.data!
}

/**
 * Lấy danh sách toàn bộ hồ sơ đăng ký thương hiệu rút gọn của người dùng hiện tại.
 * @param {number} page - Trang hiện tại (0-indexed).
 * @param {number} size - Số lượng phần tử mỗi trang.
 * @param {BrandStatus} [status] - Lọc theo trạng thái.
 * @returns {Promise<PaginatedResponse<BrandSummaryResponse>>} Danh sách các hồ sơ rút gọn có phân trang.
 */
export async function getMyBrands(
  page: number = 0,
  size: number = 10,
  status?: BrandStatus
): Promise<PaginatedResponse<BrandSummaryResponse>> {
  const res = await apiClient.get<
    ApiResponse<PaginatedResponse<BrandSummaryResponse>>
  >('/brands/my-requests', { params: { page, size, status } })
  return res.data.data!
}

/**
 * Lấy thông tin chi tiết của một hồ sơ thương hiệu theo ID.
 * @param {string} brandId - ID của thương hiệu cần lấy.
 * @returns {Promise<BrandResponse>} Thông tin chi tiết thương hiệu.
 */
export async function getBrandById(brandId: string): Promise<BrandResponse> {
  const res = await apiClient.get<ApiResponse<BrandResponse>>(
    `/brands/${brandId}`
  )
  return res.data.data!
}

// ─── ADMIN APIs ─────────────────────────────────────────────────────────────

/**
 * Super Admin: Lấy danh sách các hồ sơ thương hiệu.
 * @param {number} page - Trang hiện tại (0-indexed).
 * @param {number} size - Số lượng phần tử mỗi trang.
 * @param {BrandStatus} [status] - Lọc theo trạng thái.
 * @returns {Promise<PaginatedResponse<BrandSummaryResponse>>} Danh sách các hồ sơ.
 */
export async function getAdminBrands(
  page: number = 0,
  size: number = 10,
  status?: BrandStatus
): Promise<PaginatedResponse<BrandSummaryResponse>> {
  const res = await apiClient.get<
    ApiResponse<PaginatedResponse<BrandSummaryResponse>>
  >('/admin/brands', { params: { page, size, status } })
  return res.data.data!
}

/**
 * Super Admin: Lấy chi tiết hồ sơ thương hiệu.
 * @param {string} brandId - ID của thương hiệu.
 * @returns {Promise<BrandResponse>} Thông tin chi tiết.
 */
export async function getAdminBrandById(
  brandId: string
): Promise<BrandResponse> {
  const res = await apiClient.get<ApiResponse<BrandResponse>>(
    `/admin/brands/${brandId}`
  )
  return res.data.data!
}

/**
 * Super Admin: Duyệt hồ sơ thương hiệu.
 * @param {string} brandId - ID của thương hiệu.
 * @returns {Promise<BrandResponse>} Thông tin thương hiệu sau khi duyệt.
 */
export async function approveBrand(brandId: string): Promise<BrandResponse> {
  const res = await apiClient.patch<ApiResponse<BrandResponse>>(
    `/admin/brands/${brandId}/approve`
  )
  return res.data.data!
}

/**
 * Super Admin: Từ chối hồ sơ thương hiệu.
 * @param {string} brandId - ID của thương hiệu.
 * @param {{ reason: string }} data - Lý do từ chối.
 * @returns {Promise<BrandResponse>} Thông tin thương hiệu sau khi từ chối.
 */
export async function rejectBrand(
  brandId: string,
  data: { reason: string }
): Promise<BrandResponse> {
  const res = await apiClient.patch<ApiResponse<BrandResponse>>(
    `/admin/brands/${brandId}/reject`,
    data
  )
  return res.data.data!
}
