import { useCallback, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  useQuery,
  useMutation,
  useQueryClient
} from '@tanstack/react-query'
import { message } from 'antd'
import {
  createCinemaDraft,
  updateCinemaDraft,
  getCinemasByBrand,
  submitCinema,
  uploadCinemaDocuments,
  updateCinemaDocument
} from '@/api/cinema.api'
import { ROUTES } from '@/constants/routes.constants'
import { QUERY_KEYS } from '@/constants/query-keys.constants'
import { isNetworkError, extractErrorMessage } from '@/lib/error-handler'
import type { ApiError } from '@/lib/axios'
import { getErrorMessage, type ErrorCode } from '@/constants/error-codes.constants'
import type {
  CinemaBasicInfoValues,
  CinemaDocumentsFormValues,
  CinemaDocumentDto,
  CinemaDocumentType
} from '@/types/cinema.types'
import type { DocumentUploadItem } from '@/types/brand.types'

// ─── Form types ─────────────────────────────────────────────────────────────

export interface CinemaOnboardingFormData {
  basicInfo: CinemaBasicInfoValues
  documents: CinemaDocumentsFormValues
}

const defaultFormData: CinemaOnboardingFormData = {
  basicInfo: {
    name: '',
    address: '',
    provinceName: '',
    lat: 0,
    longitude: 0
  },
  documents: {
    branchBusinessCertificate: null,
    fireSafetyCertificate: null,
    foodSafetyLicense: null,
    premisesLeaseContract: null,
    cinemaLocationLicense: null
  }
}

// ─── Mapping helpers ─────────────────────────────────────────────────────────

const mapDocToItem = (
  docs: CinemaDocumentDto[],
  type: CinemaDocumentType
): DocumentUploadItem | null => {
  const doc = docs.find((d) => d.documentType === type)
  if (!doc) return null
  return {
    files: [],
    previewUrls: doc.fileUrls?.map((f) => f.fileUrl) || [],
    existingFiles: doc.fileUrls || [],
    deletedFileIds: [],
    note: doc.documentNote || '',
    isSaved: true,
    hasPersistedDocument: true
  }
}

const mapDocsToFormValues = (docs: CinemaDocumentDto[]): CinemaDocumentsFormValues => ({
  branchBusinessCertificate: mapDocToItem(docs, 'BRANCH_BUSINESS_CERTIFICATE'),
  fireSafetyCertificate: mapDocToItem(docs, 'FIRE_SAFETY_CERTIFICATE'),
  foodSafetyLicense: mapDocToItem(docs, 'FOOD_SAFETY_LICENSE'),
  premisesLeaseContract: mapDocToItem(docs, 'PREMISES_LEASE_CONTRACT'),
  cinemaLocationLicense: mapDocToItem(docs, 'CINEMA_LOCATION_LICENSE')
})

const documentTypeToFormKey: Record<CinemaDocumentType, keyof CinemaDocumentsFormValues> = {
  BRANCH_BUSINESS_CERTIFICATE: 'branchBusinessCertificate',
  FIRE_SAFETY_CERTIFICATE: 'fireSafetyCertificate',
  FOOD_SAFETY_LICENSE: 'foodSafetyLicense',
  PREMISES_LEASE_CONTRACT: 'premisesLeaseContract',
  CINEMA_LOCATION_LICENSE: 'cinemaLocationLicense'
}

// ─── Hook ────────────────────────────────────────────────────────────────────

/**
 * Custom hook quản lý toàn bộ quy trình đăng ký Cinema KYB.
 * @param brandId - ID của thương hiệu sở hữu rạp này.
 */
export function useCinemaKyb(brandId: string) {
  const navigate = useNavigate()
  const queryClient = useQueryClient()

  const [currentStep, setCurrentStep] = useState(0)
  const [formData, setFormData] = useState<CinemaOnboardingFormData>(defaultFormData)
  const [stepError, setStepError] = useState<string | null>(null)

  // 1. Query lấy danh sách rạp của brand
  const {
    data: cinemas,
    isFetching: isLoadingCinemas
  } = useQuery({
    queryKey: QUERY_KEYS.cinemas.byBrand(brandId),
    queryFn: () => getCinemasByBrand(brandId),
    enabled: !!brandId,
    staleTime: 0
  })

  // Lấy rạp chính (primary)
  const primaryCinema = cinemas?.find((c) => c.isPrimary) ?? null
  const cinemaId = primaryCinema?.cinemaId ?? null

  // State để đánh dấu cinema nào đã được đồng bộ vào form
  const [syncedCinemaId, setSyncedCinemaId] = useState<string | null>(null)

  // Đồng bộ dữ liệu cinema vào form (trong render phase)
  // TODO: khi backend trả về documents trong CinemaResponse, map vào đây
  if (primaryCinema && cinemaId && syncedCinemaId !== cinemaId) {
    setSyncedCinemaId(cinemaId)
    setFormData({
      basicInfo: {
        name: primaryCinema.name,
        address: primaryCinema.address,
        provinceName: primaryCinema.provinceName,
        lat: primaryCinema.lat,
        longitude: primaryCinema.longitude
      },
      documents: defaultFormData.documents
    })
    setCurrentStep(1)
  }

  // 2. Mutations
  const createCinemaMutation = useMutation({
    mutationFn: (req: CinemaBasicInfoValues) => createCinemaDraft(brandId, req),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.cinemas.byBrand(brandId) })
    }
  })

  // ─── Handlers ───────────────────────────────────────────────────────────────

  const handleBasicInfoNext = useCallback(
    async (values: CinemaBasicInfoValues) => {
      setStepError(null)
      try {
        const hasChanged =
          values.name !== formData.basicInfo.name ||
          values.address !== formData.basicInfo.address ||
          values.provinceName !== formData.basicInfo.provinceName ||
          values.lat !== formData.basicInfo.lat ||
          values.longitude !== formData.basicInfo.longitude

        if (cinemaId) {
          if (hasChanged) {
            await updateCinemaDraft(cinemaId, values)
            queryClient.invalidateQueries({ queryKey: QUERY_KEYS.cinemas.byBrand(brandId) })
          }
        } else {
          await createCinemaMutation.mutateAsync(values)
        }

        setFormData((prev) => ({ ...prev, basicInfo: values }))
        setCurrentStep(1)
      } catch (err: unknown) {
        if (isNetworkError(err)) {
          message.error(extractErrorMessage(err))
        } else {
          const apiErr = err as ApiError
          const code = apiErr?.response?.data?.error?.code as ErrorCode
          setStepError(getErrorMessage(code))
        }
        throw err
      }
    },
    [cinemaId, brandId, formData.basicInfo, createCinemaMutation, queryClient]
  )

  const handleDocumentSave = useCallback(
    async (type: CinemaDocumentType, item: DocumentUploadItem): Promise<DocumentUploadItem | null> => {
      if (!cinemaId) throw new Error('cinemaId không tồn tại.')
      setStepError(null)
      try {
        const retainedIds = item.existingFiles
          .filter((f) => !item.deletedFileIds.includes(f.id))
          .map((f) => f.id)

        if (item.hasPersistedDocument) {
          await updateCinemaDocument(
            cinemaId,
            type,
            item.files,
            retainedIds,
            item.deletedFileIds,
            item.note
          )
        } else {
          await uploadCinemaDocuments(cinemaId, type, item.files, item.note)
        }

        // Re-fetch cinemas để lấy documents mới nhất
        const updated = await getCinemasByBrand(brandId)
        queryClient.setQueryData(QUERY_KEYS.cinemas.byBrand(brandId), updated)

        const updatedPrimary = updated.find((c) => c.isPrimary)
        // TODO: khi backend trả về documents trong CinemaResponse thì map vào form
        // Tạm thời mark isSaved = true
        const savedItem: DocumentUploadItem = { ...item, isSaved: true }
        setFormData((prev) => ({
          ...prev,
          documents: {
            ...prev.documents,
            [documentTypeToFormKey[type]]: savedItem
          }
        }))
        void updatedPrimary
        return savedItem
      } catch (err: unknown) {
        if (isNetworkError(err)) {
          message.error(extractErrorMessage(err))
        } else {
          const apiErr = err as ApiError
          const code = apiErr?.response?.data?.error?.code as ErrorCode
          setStepError(getErrorMessage(code))
        }
        throw err
      }
    },
    [cinemaId, brandId, queryClient]
  )

  const handleDocumentsNext = useCallback(() => {
    setCurrentStep(2)
  }, [])

  const handleFinalSubmit = useCallback(async () => {
    if (!cinemaId) return
    setStepError(null)
    try {
      await submitCinema(cinemaId)
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.cinemas.byBrand(brandId) })
      navigate(ROUTES.MANAGE.BRAND_ONBOARDING_STATUS)
    } catch (err: unknown) {
      if (isNetworkError(err)) {
        message.error(extractErrorMessage(err))
      } else {
        const apiErr = err as ApiError
        const code = apiErr?.response?.data?.error?.code as ErrorCode
        setStepError(getErrorMessage(code))
      }
      throw err
    }
  }, [cinemaId, brandId, navigate, queryClient])

  const handleBack = useCallback(
    () => setCurrentStep((prev) => Math.max(0, prev - 1)),
    []
  )

  return {
    primaryCinema,
    cinemaId,
    currentStep,
    formData,
    isLoading: isLoadingCinemas,
    stepError,
    handleBasicInfoNext,
    handleDocumentSave,
    handleDocumentsNext,
    handleFinalSubmit,
    handleBack
  }
}
