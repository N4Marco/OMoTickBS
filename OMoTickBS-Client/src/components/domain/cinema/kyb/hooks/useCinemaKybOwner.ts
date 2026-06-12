import { useCallback, useEffect, useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import {
  createCinemaDraft,
  updateCinemaDraft,
  getCinemasByBrand,
  submitCinema,
  uploadCinemaDocuments,
  updateCinemaDocument,
  getCinemaKybDetail
} from '@/api/cinema.api'
import { getMyBrand } from '@/api/brand.api'
import { QUERY_KEYS } from '@/constants/query-keys.constants'
import { useAuth } from '@/components/domain/auth/hooks/useAuth'
import { useError } from '@/hooks/use-error'
import { toast } from '@/lib/toast'
import type {
  CinemaKybOwnerDetailResponse,
  CinemaDocumentType,
  CinemaKybOwnerSummaryDto,
  CKybODDocumentDto,
  CinemaDocKybUpdateResponse,
  CinemaDocKybUploadResponse,
  CinemaKybCreateResponse,
  CinemaKybUpdateResponse,
  CinemaKybSubmitResponse
} from '@/types/cinema/cinema.dto'
import type { ApiError } from '@/lib/error-handler'
import type {
  CinemaBasicInfoCoreValues,
  CinemaDocumentsFormValues,
  CinemaPreviewData
} from '@/types/cinema/cinema.form'
import type { DocumentUploadItem } from '@/types/brand/brand.form'
import type { BrandKybOwnerResponse } from '@/types/brand/brand.dto'

export function useCinemaKybOwner() {
  const { isAuthenticated } = useAuth()
  const queryClient = useQueryClient()
  const { handleError } = useError()

  const [selectedCinemaId, setSelectedCinemaId] = useState<string | null>(null)
  const [currentStep, setCurrentStep] = useState(0)

  // Fetch Brand Info
  const {
    data: brandDetail,
    isLoading: isLoadingBrand,
    error: brandError
  } = useQuery<BrandKybOwnerResponse | null, ApiError>({
    queryKey: QUERY_KEYS.brands.my(),
    queryFn: getMyBrand,
    enabled: isAuthenticated,
    staleTime: 5 * 60 * 1000
  })

  const brandId = brandDetail?.id

  // Fetch Cinemas List by Brand
  const {
    data: cinemas,
    isLoading: isLoadingCinemas,
    error: cinemasError
  } = useQuery<CinemaKybOwnerSummaryDto[], ApiError>({
    queryKey: QUERY_KEYS.cinemas.byBrand(brandId || ''),
    queryFn: () => getCinemasByBrand(brandId || ''),
    enabled: !!brandId,
    staleTime: 0
  })

  // Fetch Selected Cinema Detail
  const isCreatingNew = selectedCinemaId === 'new'
  const isValidCinemaId = selectedCinemaId !== null && !isCreatingNew

  const {
    data: selectedCinemaDetail,
    isLoading: isLoadingDetail,
    error: detailError
  } = useQuery<CinemaKybOwnerDetailResponse, ApiError>({
    queryKey: QUERY_KEYS.cinemas.detail(selectedCinemaId || ''),
    queryFn: () => getCinemaKybDetail(selectedCinemaId || ''),
    enabled: isValidCinemaId,
    staleTime: 5 * 60 * 1000
  })

  useEffect(() => {
    const error = brandError || cinemasError || detailError
    if (error) handleError(error)
  }, [brandError, cinemasError, detailError, handleError])

  // Xử lý initial step (giống brand) để sync step tự động khi load
  const [prevCinemaDetailId, setPrevCinemaDetailId] = useState<
    string | undefined
  >(undefined)
  if (selectedCinemaDetail && selectedCinemaDetail.id !== prevCinemaDetailId) {
    setPrevCinemaDetailId(selectedCinemaDetail.id)
    let initialStep = 1 // Rạp đã tồn tại trong DB, ít nhất đã xong Basic Info (step 0)
    if (selectedCinemaDetail.status !== 'DRAFT') {
      initialStep = 2
    }
    setCurrentStep(initialStep)
  }

  // Map to form values
  const selectedCinema: CinemaPreviewData | null = selectedCinemaDetail
    ? {
        cinemaId: selectedCinemaDetail.id,
        cinemaBasicInfo: {
          name: selectedCinemaDetail.name,
          address: selectedCinemaDetail.address,
          provinceName: selectedCinemaDetail.provinceName,
          lat: selectedCinemaDetail.lat,
          lng: selectedCinemaDetail.lng,
          hotline: selectedCinemaDetail.hotline ?? '',
          description: selectedCinemaDetail.description ?? ''
        },
        documents: mapDocsToFormValues(selectedCinemaDetail.documents)
      }
    : isCreatingNew
      ? {
          cinemaId: 'new',
          cinemaBasicInfo: {
            name: '',
            address: '',
            provinceName: '',
            lat: 0,
            lng: 0,
            hotline: '',
            description: ''
          },
          documents: mapDocsToFormValues([])
        }
      : null

  // ─── Mutations ─────────────────────────────────────────────────────────────

  const createCinemaMutation = useMutation({
    mutationFn: (values: CinemaBasicInfoCoreValues) => {
      return createCinemaDraft(brandId || '', values)
    },
    onSuccess: (data: CinemaKybCreateResponse | undefined) => {
      setCurrentStep(1)
      if (data && data.cinemaId) {
        toast.success('Đã tạo nháp rạp mới!')

        // Seed detail cache trước khi set selectedCinemaId để tránh
        // useQuery tự động gọi GET detail khi enabled flip thành true
        const detailCache: CinemaKybOwnerDetailResponse = {
          id: data.cinemaId,
          name: data.name,
          logoUrl: data.logoUrl,
          description: null,
          hotline: null,
          address: data.address,
          provinceName: data.provinceName,
          lat: data.lat,
          lng: data.lng,
          status: 'DRAFT',
          rejectionMessage: null,
          submittedAt: null,
          documents: []
        }
        queryClient.setQueryData(
          QUERY_KEYS.cinemas.detail(data.cinemaId),
          detailCache
        )

        setSelectedCinemaId(data.cinemaId)

        if (brandId) {
          queryClient.setQueryData(
            QUERY_KEYS.cinemas.byBrand(brandId),
            (oldList: CinemaKybOwnerSummaryDto[] | undefined) => {
              const newCinema: CinemaKybOwnerSummaryDto = {
                id: data.cinemaId,
                name: data.name,
                isPrimary: data.isPrimary,
                logoUrl: data.logoUrl,
                status: 'DRAFT',
                verifyAt: null,
                verifyBy: null,
                submittedAt: null,
                createdAt: data.createdAt,
                rejectionMessage: null
              }
              return oldList ? [...oldList, newCinema] : [newCinema]
            }
          )
        }
      }
    },
    onError: handleError
  })

  const updateCinemaMutation = useMutation({
    mutationFn: ({
      cinemaId,
      values
    }: {
      cinemaId: string
      values: CinemaBasicInfoCoreValues
    }) => updateCinemaDraft(cinemaId, values),
    onSuccess: (res: CinemaKybUpdateResponse, variables) => {
      setCurrentStep(1)
      toast.success('Đã cập nhật thông tin rạp!')
      const cinemaId = variables.cinemaId

      if (brandId) {
        queryClient.setQueryData(
          QUERY_KEYS.cinemas.byBrand(brandId),
          (oldList: CinemaKybOwnerSummaryDto[] | undefined) => {
            if (!oldList) return oldList
            return oldList.map((item) =>
              item.id === cinemaId ? { ...item, ...res } : item
            )
          }
        )
      }

      queryClient.setQueryData(
        QUERY_KEYS.cinemas.detail(cinemaId),
        (oldDetail: CinemaKybOwnerDetailResponse | undefined) => {
          if (!oldDetail) return oldDetail
          return { ...oldDetail, ...res }
        }
      )
    },
    onError: handleError
  })

  const saveDocumentMutation = useMutation({
    mutationFn: async ({
      cinemaId,
      type,
      item
    }: {
      cinemaId: string
      type: CinemaDocumentType
      item: DocumentUploadItem
    }) => {
      const retainedIds = item.existingFiles
        .filter((f) => !item.deletedFileIds.includes(f.id))
        .map((f) => f.id)

      let apiResponse:
        | CinemaDocKybUpdateResponse
        | CinemaDocKybUploadResponse
        | null
      const exists = selectedCinemaDetail?.documents?.some(
        (d) => d.documentType === type
      )

      if (exists) {
        apiResponse = await updateCinemaDocument(cinemaId, type, {
          newFiles: item.files,
          retainedIds,
          deletedIds: item.deletedFileIds,
          note: item.note,
          documentNumber: item.documentNumber,
          legalRepresentativeName: item.legalRepresentativeName,
          issueDate: item.issueDate,
          expiryDate: item.expiryDate
        })
      } else {
        apiResponse = await uploadCinemaDocuments(cinemaId, type, {
          files: item.files,
          note: item.note,
          documentNumber: item.documentNumber,
          legalRepresentativeName: item.legalRepresentativeName,
          issueDate: item.issueDate,
          expiryDate: item.expiryDate
        })
      }

      return { type, item, updatedDocs: apiResponse }
    },
    onSuccess: async (data) => {
      if (!data?.updatedDocs) return
      toast.success('Đã lưu tài liệu thành công!')

      if (isValidCinemaId) {
        queryClient.setQueryData(
          QUERY_KEYS.cinemas.detail(selectedCinemaId || ''),
          (old: CinemaKybOwnerDetailResponse | undefined) =>
            updateCinemaDetailDocsCacheHelper(old, data.type, data.updatedDocs)
        )
      }

      if (brandId) {
        // Có thể update cache list hoặc gọi lại list, ở đây gọi lại list cho an toàn
        const updated = await getCinemasByBrand(brandId)
        queryClient.setQueryData(QUERY_KEYS.cinemas.byBrand(brandId), updated)
      }
    },
    onError: handleError
  })

  const submitCinemaMutation = useMutation({
    mutationFn: (cinemaId: string) => submitCinema(cinemaId),
    onSuccess: (res: CinemaKybSubmitResponse, cinemaId) => {
      toast.success('Đã nộp hồ sơ KYB thành công! Vui lòng chờ xét duyệt.')
      if (brandId) {
        queryClient.setQueryData(
          QUERY_KEYS.cinemas.byBrand(brandId),
          (oldList: CinemaKybOwnerSummaryDto[] | undefined) => {
            if (!oldList) return oldList
            return oldList.map((item) =>
              item.id === cinemaId ? { ...item, ...res } : item
            )
          }
        )
      }
      queryClient.setQueryData(
        QUERY_KEYS.cinemas.detail(cinemaId),
        (oldDetail: CinemaKybOwnerDetailResponse | undefined) => {
          if (!oldDetail) return oldDetail
          return { ...oldDetail, ...res }
        }
      )
    },
    onError: handleError
  })

  // ─── Handlers ───────────────────────────────────────────────────────────────

  const handleSelectCinema = useCallback((cinemaId: string) => {
    setSelectedCinemaId(cinemaId)
    setPrevCinemaDetailId(undefined) // Force recalculate initial step
  }, [])

  const handleAddCinema = useCallback(() => {
    setSelectedCinemaId('new')
    setPrevCinemaDetailId(undefined)
    setCurrentStep(0)
  }, [])

  const handleBasicInfoNext = useCallback(
    async (values: CinemaBasicInfoCoreValues) => {
      if (isValidCinemaId) {
        updateCinemaMutation.mutate({
          cinemaId: selectedCinemaId || '',
          values
        })
      } else {
        createCinemaMutation.mutate(values)
      }
    },
    [
      isValidCinemaId,
      selectedCinemaId,
      updateCinemaMutation,
      createCinemaMutation
    ]
  )

  const handleDocumentSave = useCallback(
    async (
      cinemaId: string,
      type: CinemaDocumentType,
      item: DocumentUploadItem
    ): Promise<DocumentUploadItem | null> => {
      const result = await saveDocumentMutation.mutateAsync({
        cinemaId,
        type,
        item
      })
      const updatedDocs = result.updatedDocs
      if (!updatedDocs) return null

      return {
        files: [],
        existingFiles: updatedDocs.medias ?? [],
        deletedFileIds: [],
        note: updatedDocs.documentNote ?? '',
        documentNumber: updatedDocs.documentNumber ?? '',
        legalRepresentativeName: updatedDocs.legalRepresentativeName ?? '',
        issueDate: updatedDocs.issueDate ?? '',
        expiryDate: updatedDocs.expiryDate ?? ''
      }
    },
    [saveDocumentMutation]
  )

  const handleBasicInfoDirectNext = useCallback(() => setCurrentStep(1), [])
  const handleDocumentsNext = useCallback(() => setCurrentStep(2), [])
  const handleFinalSubmit = useCallback(
    async (cinemaId: string) => {
      await submitCinemaMutation.mutateAsync(cinemaId)
    },
    [submitCinemaMutation]
  )
  const handleBack = useCallback(
    () => setCurrentStep((prev) => Math.max(0, prev - 1)),
    []
  )

  return {
    cinemas,
    selectedCinemaId,
    selectedCinema,
    selectedCinemaStatus: selectedCinemaDetail?.status ?? null,
    currentStep,
    isLoadingList: isLoadingBrand || isLoadingCinemas,
    isLoadingDetail: isValidCinemaId && isLoadingDetail,
    isSubmitting:
      createCinemaMutation.isPending ||
      updateCinemaMutation.isPending ||
      saveDocumentMutation.isPending ||
      submitCinemaMutation.isPending,
    handleSelectCinema,
    handleAddCinema,
    handleBasicInfoNext,
    handleBasicInfoDirectNext,
    handleDocumentSave,
    handleDocumentsNext,
    handleFinalSubmit,
    handleBack
  }
}

// ─── Pure Helper Functions ───────────────────────────────────────────────────

function mapDocToItem(
  docs: CKybODDocumentDto[],
  type: CinemaDocumentType
): DocumentUploadItem {
  const doc = docs.find((d) => d.documentType === type)
  if (!doc) {
    return {
      files: [],
      existingFiles: [],
      deletedFileIds: [],
      note: '',
      documentNumber: '',
      legalRepresentativeName: '',
      issueDate: '',
      expiryDate: ''
    }
  }
  return {
    files: [],
    existingFiles: doc.medias ?? [],
    deletedFileIds: [],
    note: doc.documentNote ?? '',
    documentNumber: doc.documentNumber ?? '',
    legalRepresentativeName: doc.legalRepresentativeName ?? '',
    issueDate: doc.issueDate ?? '',
    expiryDate: doc.expiryDate ?? ''
  }
}

function mapDocsToFormValues(
  docs: CKybODDocumentDto[]
): CinemaDocumentsFormValues {
  return {
    branchBusinessCertificate: mapDocToItem(
      docs,
      'BRANCH_BUSINESS_CERTIFICATE'
    ),
    fireSafetyCertificate: mapDocToItem(docs, 'FIRE_SAFETY_CERTIFICATE'),
    foodSafetyLicense: mapDocToItem(docs, 'FOOD_SAFETY_LICENSE'),
    premisesLeaseContract: mapDocToItem(docs, 'PREMISES_LEASE_CONTRACT'),
    cinemaLocationLicense: mapDocToItem(docs, 'CINEMA_LOCATION_LICENSE')
  }
}

function updateCinemaDetailDocsCacheHelper(
  oldCinemaData: CinemaKybOwnerDetailResponse | undefined,
  fileType: CinemaDocumentType,
  updatedDocsRes: CinemaDocKybUpdateResponse | CinemaDocKybUploadResponse | null
): CinemaKybOwnerDetailResponse | undefined {
  if (!oldCinemaData) return oldCinemaData

  const docs = oldCinemaData.documents ?? []

  let updatedDocs
  if (!updatedDocsRes) {
    updatedDocs = docs.filter((d) => d.documentType !== fileType)
  } else {
    const exists = docs.some((d) => d.documentType === fileType)
    if (exists) {
      updatedDocs = docs.map((d) => {
        if (d.documentType === fileType) {
          return {
            ...d,
            ...updatedDocsRes,
            documentNote: updatedDocsRes.documentNote ?? ''
          }
        }
        return d
      })
    } else {
      updatedDocs = [
        ...docs,
        {
          id: '',
          documentType: fileType,
          ...updatedDocsRes,
          documentNote: updatedDocsRes.documentNote ?? ''
        }
      ]
    }
  }

  return {
    ...oldCinemaData,
    documents: updatedDocs
  }
}
