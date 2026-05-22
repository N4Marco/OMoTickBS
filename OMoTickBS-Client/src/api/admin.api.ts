import { apiClient } from '@/lib/axios'
import type { ApiResponse, PaginatedResponse } from '@/types/shared/api.types'
import type {
  BrandStatus,
  BrandReviewSummaryResponse,
  BrandReviewDetailResponse,
  BrandKybApproveResponse,
  BrandKybRejectResponse
} from '@/types/brand/brand.dto'
import type {
  CinemaStatus,
  CinemaReviewSummaryResponse,
  CinemaReviewDetailResponse,
  CinemaKybApproveResponse,
  CinemaKybRejectResponse
} from '@/types/cinema/cinema.dto'

// ─── Brand Admin Review ───────────────────────────────────────────────────────

/**
 * Lấy danh sách hồ sơ Brand theo trạng thái để duyệt (phân trang).
 */
export async function getAdminBrandReviewQueue(
  status: BrandStatus = 'PENDING',
  page = 0,
  size = 20
): Promise<PaginatedResponse<BrandReviewSummaryResponse>> {
  const res = await apiClient.get<ApiResponse<PaginatedResponse<BrandReviewSummaryResponse>>>(
    '/admin/brands/review',
    { params: { status, page, size } }
  )
  return res.data.data!
}

/**
 * Lấy chi tiết hồ sơ Brand để duyệt.
 */
export async function getAdminBrandReviewDetail(
  brandId: string
): Promise<BrandReviewDetailResponse> {
  const res = await apiClient.get<ApiResponse<BrandReviewDetailResponse>>(
    `/admin/brands/review/${brandId}`
  )
  return res.data.data!
}

/**
 * Phê duyệt hồ sơ Brand.
 */
export async function approveBrand(brandId: string): Promise<BrandKybApproveResponse> {
  const res = await apiClient.patch<ApiResponse<BrandKybApproveResponse>>(
    `/admin/brands/review/${brandId}/approve`
  )
  return res.data.data!
}

/**
 * Từ chối hồ sơ Brand kèm lý do.
 */
export async function rejectBrand(
  brandId: string,
  reason: string
): Promise<BrandKybRejectResponse> {
  const res = await apiClient.patch<ApiResponse<BrandKybRejectResponse>>(
    `/admin/brands/review/${brandId}/reject`,
    { reason }
  )
  return res.data.data!
}

// ─── Cinema Admin Review ──────────────────────────────────────────────────────

/**
 * Lấy danh sách hồ sơ Cinema theo trạng thái để duyệt (phân trang).
 */
export async function getAdminCinemaKybQueue(
  status: CinemaStatus = 'PENDING',
  page = 0,
  size = 20
): Promise<PaginatedResponse<CinemaReviewSummaryResponse>> {
  const res = await apiClient.get<ApiResponse<PaginatedResponse<CinemaReviewSummaryResponse>>>(
    '/admin/cinemas/review',
    { params: { status, page, size } }
  )
  return res.data.data!
}

/**
 * Lấy chi tiết hồ sơ Cinema để duyệt.
 */
export async function getAdminCinemaKybDetail(
  cinemaId: string
): Promise<CinemaReviewDetailResponse> {
  const res = await apiClient.get<ApiResponse<CinemaReviewDetailResponse>>(
    `/admin/cinemas/review/${cinemaId}`
  )
  return res.data.data!
}

/**
 * Phê duyệt hồ sơ Cinema KYB.
 */
export async function approveCinemaKyb(cinemaId: string): Promise<CinemaKybApproveResponse> {
  const res = await apiClient.patch<ApiResponse<CinemaKybApproveResponse>>(
    `/admin/cinemas/review/${cinemaId}/approve`
  )
  return res.data.data!
}

/**
 * Từ chối hồ sơ Cinema KYB kèm lý do.
 */
export async function rejectCinemaKyb(
  cinemaId: string,
  reason: string
): Promise<CinemaKybRejectResponse> {
  const res = await apiClient.patch<ApiResponse<CinemaKybRejectResponse>>(
    `/admin/cinemas/review/${cinemaId}/reject`,
    { reason }
  )
  return res.data.data!
}
