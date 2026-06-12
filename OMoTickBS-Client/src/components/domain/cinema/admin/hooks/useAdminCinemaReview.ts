import { useEffect, useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import {
  getAdminCinemaKybQueue,
  getAdminCinemaKybDetail,
  approveCinemaKyb,
  rejectCinemaKyb
} from '@/api/admin.api'
import { QUERY_KEYS } from '@/constants/query-keys.constants'
import type {
  CinemaStatus,
  CinemaReviewSummaryResponse,
  CinemaReviewDetailResponse
} from '@/types/cinema/cinema.dto'
import type { ApiResponse } from '@/types/shared/api.types'
import type { ApiError } from '@/lib/error-handler'
import { useError } from '@/hooks/use-error'
import { toast } from '@/lib/toast'

export function useAdminCinemaReview() {
  const queryClient = useQueryClient()
  const { handleError } = useError()

  const [selectedCinemaId, setSelectedCinemaId] = useState<string | null>(null)
  const [page, setPage] = useState(0)
  const [size] = useState(10)
  const status: CinemaStatus = 'PENDING'

  // Query lấy danh sách cinema cần duyệt (Summary)
  const {
    data: queueData,
    isLoading: isLoadingQueue,
    isPlaceholderData,
    error: summaryError
  } = useQuery<ApiResponse<CinemaReviewSummaryResponse[]>, ApiError>({
    queryKey: QUERY_KEYS.admin.cinemas.queue(status, page, size),
    queryFn: () => getAdminCinemaKybQueue(status, page, size),
    placeholderData: (previousData) => previousData,
    staleTime: 5 * 60 * 1000
  })

  // Query lấy thông tin chi tiết hồ sơ cinema (Detail)
  const {
    data: detailData,
    isLoading: isLoadingDetail,
    error: detailError
  } = useQuery<CinemaReviewDetailResponse, ApiError>({
    queryKey: QUERY_KEYS.admin.cinemas.detail(selectedCinemaId || ''),
    queryFn: () => getAdminCinemaKybDetail(selectedCinemaId || ''),
    enabled: !!selectedCinemaId,
    staleTime: 5 * 60 * 1000
  })

  // Xử lý lỗi từ các API Query
  useEffect(() => {
    const error = summaryError || detailError
    if (error) handleError(error)
  }, [summaryError, detailError, handleError])

  // Mutation duyệt cinema
  const approveMutation = useMutation({
    mutationFn: () => approveCinemaKyb(selectedCinemaId || ''),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.admin.cinemas.all })
      toast.success('Đã phê duyệt rạp thành công.')
      setSelectedCinemaId(null) // Quay lại danh sách hàng chờ
    },
    onError: handleError
  })

  // Mutation từ chối cinema
  const rejectMutation = useMutation({
    mutationFn: (reason: string) =>
      rejectCinemaKyb(selectedCinemaId || '', reason),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.admin.cinemas.all })
      toast.success('Đã từ chối hồ sơ rạp thành công.')
      setSelectedCinemaId(null) // Quay lại danh sách hàng chờ
    },
    onError: handleError
  })

  const handlePageChange = (newPage: number) => {
    setPage(newPage)
  }

  return {
    selectedCinemaId,
    setSelectedCinemaId,
    page,
    size,
    queueData,
    isLoadingQueue,
    isPlaceholderData,
    handlePageChange,
    detailData,
    isLoadingDetail,
    approveCinema: approveMutation.mutateAsync,
    isApproving: approveMutation.isPending,
    rejectCinema: rejectMutation.mutateAsync,
    isRejecting: rejectMutation.isPending
  }
}
