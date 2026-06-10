import { useEffect, useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import {
  getAdminBrandReviewQueue,
  getAdminBrandReviewDetail,
  approveBrand,
  rejectBrand
} from '@/api/admin.api'
import { QUERY_KEYS } from '@/constants/query-keys.constants'
import type {
  BrandStatus,
  BrandReviewSummaryResponse,
  BrandReviewDetailResponse
} from '@/types/brand/brand.dto'
import type { ApiResponse } from '@/types/shared/api.types'
import type { ApiError } from '@/lib/error-handler'
import { useError } from '@/hooks/use-error'
import { toast } from '@/lib/toast'

export function useAdminBrandReview() {
  const queryClient = useQueryClient()
  const { handleError } = useError()

  const [selectedBrandId, setSelectedBrandId] = useState<string | null>(null)
  const [page, setPage] = useState(0)
  const [size] = useState(10)
  const status: BrandStatus = 'PENDING'

  // Query lấy danh sách brand cần duyệt (Summary)
  const {
    data: queueData,
    isLoading: isLoadingQueue,
    isPlaceholderData,
    error: summaryError
  } = useQuery<ApiResponse<BrandReviewSummaryResponse[]>, ApiError>({
    queryKey: QUERY_KEYS.admin.brands.queue(status, page, size),
    queryFn: () => getAdminBrandReviewQueue(status, page, size),
    placeholderData: (previousData) => previousData,
    staleTime: 5 * 60 * 1000
  })

  // Query lấy thông tin chi tiết hồ sơ brand (Detail)
  const {
    data: detailData,
    isLoading: isLoadingDetail,
    error: detailError
  } = useQuery<BrandReviewDetailResponse, ApiError>({
    queryKey: QUERY_KEYS.admin.brands.detail(selectedBrandId || ''),
    queryFn: () => getAdminBrandReviewDetail(selectedBrandId || ''),
    enabled: !!selectedBrandId,
    staleTime: 5 * 60 * 1000
  })

  // Xử lý lỗi từ các API Query
  useEffect(() => {
    const error = summaryError || detailError
    if (error) handleError(error)
  }, [summaryError, detailError, handleError])

  // Mutation duyệt brand
  const approveMutation = useMutation({
    mutationFn: () => approveBrand(selectedBrandId || ''),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.admin.brands.all })
      toast.success('Đã phê duyệt thương hiệu thành công.')
      setSelectedBrandId(null) // Quay lại danh sách hàng chờ
    },
    onError: handleError
  })

  // Mutation từ chối brand
  const rejectMutation = useMutation({
    mutationFn: (reason: string) => rejectBrand(selectedBrandId || '', reason),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.admin.brands.all })
      toast.success('Đã từ chối hồ sơ thương hiệu thành công.')
      setSelectedBrandId(null) // Quay lại danh sách hàng chờ
    },
    onError: handleError
  })

  const handlePageChange = (newPage: number) => {
    setPage(newPage)
  }

  return {
    selectedBrandId,
    setSelectedBrandId,
    page,
    size,
    queueData,
    isLoadingQueue,
    isPlaceholderData,
    handlePageChange,
    detailData,
    isLoadingDetail,
    approveBrand: approveMutation.mutateAsync,
    isApproving: approveMutation.isPending,
    rejectBrand: rejectMutation.mutateAsync,
    isRejecting: rejectMutation.isPending
  }
}
