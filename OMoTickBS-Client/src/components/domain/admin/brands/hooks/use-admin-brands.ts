import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { message } from 'antd'
import {
  getAdminBrands,
  approveBrand,
  rejectBrand,
  getAdminBrandById
} from '@/api/brand.api'
import { QUERY_KEYS } from '@/constants/query-keys.constants'
import type { BrandStatus } from '@/types/brand.types'

/**
 * Hook quản lý trạng thái và logic gọi API cho màn hình duyệt hồ sơ thương hiệu (Super Admin).
 */
export const useAdminBrands = () => {
  const queryClient = useQueryClient()
  const [currentPage, setCurrentPage] = useState(0)
  const [pageSize, setPageSize] = useState(10)
  const [statusFilter, setStatusFilter] = useState<BrandStatus | undefined>(
    'PENDING'
  )

  const [selectedBrandId, setSelectedBrandId] = useState<string | null>(null)
  const [isDetailModalVisible, setIsDetailModalVisible] = useState(false)
  const [isRejectModalVisible, setIsRejectModalVisible] = useState(false)
  const [rejectReason, setRejectReason] = useState('')

  const filters = { page: currentPage, size: pageSize, status: statusFilter }

  const { data, isLoading } = useQuery({
    queryKey: QUERY_KEYS.admin.brands.list(filters),
    queryFn: () => getAdminBrands(currentPage, pageSize, statusFilter)
  })

  const { data: brandDetail, isLoading: isDetailLoading } = useQuery({
    queryKey: QUERY_KEYS.admin.brands.detail(selectedBrandId!),
    queryFn: () => getAdminBrandById(selectedBrandId!),
    enabled: !!selectedBrandId
  })

  const approveMutation = useMutation({
    mutationFn: approveBrand,
    onSuccess: () => {
      message.success('Đã duyệt hồ sơ thương hiệu')
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.admin.brands.all })
      setIsDetailModalVisible(false)
      setSelectedBrandId(null)
    },
    onError: (err: unknown) => {
      message.error((err as Error)?.message || 'Lỗi khi duyệt hồ sơ')
    }
  })

  const rejectMutation = useMutation({
    mutationFn: ({ id, reason }: { id: string; reason: string }) =>
      rejectBrand(id, { reason }),
    onSuccess: () => {
      message.success('Đã từ chối hồ sơ thương hiệu')
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.admin.brands.all })
      setIsRejectModalVisible(false)
      setRejectReason('')
      setIsDetailModalVisible(false)
      setSelectedBrandId(null)
    },
    onError: (err: unknown) => {
      message.error((err as Error)?.message || 'Lỗi khi từ chối hồ sơ')
    }
  })

  const handleSelectBrand = (id: string) => {
    setSelectedBrandId(id)
    setIsDetailModalVisible(true)
  }

  const handleCloseDetailModal = () => {
    setIsDetailModalVisible(false)
    setSelectedBrandId(null)
  }

  const handleApprove = () => {
    if (selectedBrandId) {
      approveMutation.mutate(selectedBrandId)
    }
  }

  const handleRejectClick = () => {
    setIsRejectModalVisible(true)
  }

  const submitReject = () => {
    if (!rejectReason.trim()) {
      message.warning('Vui lòng nhập lý do từ chối')
      return
    }
    if (selectedBrandId) {
      rejectMutation.mutate({ id: selectedBrandId, reason: rejectReason })
    }
  }

  return {
    currentPage,
    setCurrentPage,
    pageSize,
    setPageSize,
    statusFilter,
    setStatusFilter,
    data,
    isLoading,
    brandDetail,
    isDetailLoading,
    selectedBrandId,
    isDetailModalVisible,
    handleSelectBrand,
    handleCloseDetailModal,
    isRejectModalVisible,
    setIsRejectModalVisible,
    rejectReason,
    setRejectReason,
    approveMutation,
    rejectMutation,
    handleApprove,
    handleRejectClick,
    submitReject
  }
}
