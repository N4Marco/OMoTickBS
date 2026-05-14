import { useCallback, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  useQuery,
  useMutation,
  useQueryClient
} from '@tanstack/react-query'
import { message } from 'antd'
import {
  createBrandDraft,
  updateBrandDraft,
  getMyBrand,
  submitBrand,
  updateBrandWithLogo,
  uploadBrandDocument,
  updateBrandDocument
} from '@/api/brand.api'
import { ROUTES } from '@/constants/routes.constants'
import { QUERY_KEYS } from '@/constants/query-keys.constants'
import { useAuthStore, selectIsAuthenticated } from '@/store'
import { isNetworkError, extractErrorMessage } from '@/lib/error-handler'
import type { ApiError } from '@/lib/axios'
import { getErrorMessage, type ErrorCode } from '@/constants/error-codes.constants'
import type {
  AllDocumentsFormValues,
  BrandBasicInfoValues,
  BrandLogoValues,
  BrandDocumentDto,
  DocumentUploadItem,
  BrandDocumentType
} from '@/types/brand.types'

/**
 * Interface đại diện cho dữ liệu form thu thập qua các bước onboarding.
 */
export interface OnboardingFormData {
  basicInfo: BrandBasicInfoValues
  logo: BrandLogoValues
  documents: AllDocumentsFormValues
}

const defaultFormData: OnboardingFormData = {
  basicInfo: { name: '', description: '' },
  logo: { logoFile: null, logoPreviewUrl: null },
  documents: {
    businessLicense: null,
    filmLicense: null,
    trademarkCertificate: null
  }
}

/**
 * Hàm trợ giúp map DTO từ backend sang định dạng UI component mong muốn.
 */
const mapDocToItem = (
  docs: BrandDocumentDto[],
  type: BrandDocumentType
): DocumentUploadItem | null => {
  const doc = docs.find((d) => d.documentType === type)
  if (!doc) return null
  return {
    files: [],
    previewUrls: doc.files?.map((f) => f.fileUrl) || [],
    existingFiles: doc.files || [],
    deletedFileIds: [],
    note: doc.documentNote || '',
    isSaved: true,
    hasPersistedDocument: true
  }
}

const mapDocsToFormValues = (
  docs: BrandDocumentDto[]
): AllDocumentsFormValues => ({
  businessLicense: mapDocToItem(docs, 'BUSINESS_REGISTRATION_CERTIFICATE'),
  filmLicense: mapDocToItem(docs, 'FILM_SCREENING_LICENSE'),
  trademarkCertificate: mapDocToItem(docs, 'TRADEMARK_CERTIFICATE')
})

const documentTypeToFormKey: Record<
  BrandDocumentType,
  keyof AllDocumentsFormValues
> = {
  BUSINESS_REGISTRATION_CERTIFICATE: 'businessLicense',
  FILM_SCREENING_LICENSE: 'filmLicense',
  TRADEMARK_CERTIFICATE: 'trademarkCertificate'
}

/**
 * Custom hook quản lý toàn bộ quy trình đăng ký (onboarding) thương hiệu.
 * Sử dụng TanStack Query để quản lý server state và đồng bộ dữ liệu.
 */
export function useBrandOnboarding() {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const isAuthenticated = useAuthStore(selectIsAuthenticated)

  // Local state cho UI và Form
  const [currentStep, setCurrentStep] = useState(0)
  const [formData, setFormData] = useState<OnboardingFormData>(defaultFormData)

  /** Lỗi inline của bước hiện tại — reset khi chuyển bước hoặc thử lại. */
  const [stepError, setStepError] = useState<string | null>(null)

  /**
   * 1. Query lấy thương hiệu của tôi
   */
  const {
    data: brandDetail,
    isFetching: isLoadingBrand
  } = useQuery({
    queryKey: QUERY_KEYS.brands.my(),
    queryFn: getMyBrand,
    enabled: isAuthenticated,
    staleTime: 0
  })

  const brandId = brandDetail?.brandId || null

  // State để đánh dấu brand nào đã được đồng bộ vào form
  const [syncedBrandId, setSyncedBrandId] = useState<string | null>(null)

  // ĐỒNG BỘ TRONG RENDER PHASE
  if (brandDetail && brandId && syncedBrandId !== brandId) {
    setSyncedBrandId(brandId)

    const docs = brandDetail.documents || []
    setFormData({
      basicInfo: {
        name: brandDetail.name,
        description: brandDetail.description ?? ''
      },
      logo: {
        logoFile: null,
        logoPreviewUrl: brandDetail.logoUrl ?? null
      },
      documents: mapDocsToFormValues(docs)
    })
    setCurrentStep(1)
  }

  /**
   * 3. Các Mutations xử lý cập nhật dữ liệu
   */
  const createDraftMutation = useMutation({
    mutationFn: createBrandDraft,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.brands.my() })
    }
  })

  // --- Event Handlers ---

  const handleCreateNew = useCallback(() => {
    setSyncedBrandId(null)
    setFormData(defaultFormData)
    setCurrentStep(0)
  }, [])

  const handleBasicInfoNext = useCallback(
    async (
      basicInfoValues: BrandBasicInfoValues,
      logoValues: BrandLogoValues
    ) => {
      setStepError(null)
      try {
        let activeBrandId = brandId

        const hasBasicInfoChanged =
          basicInfoValues.name !== formData.basicInfo.name ||
          basicInfoValues.description !== formData.basicInfo.description

        const hasLogoChanged =
          logoValues.logoFile !== formData.logo.logoFile ||
          logoValues.logoPreviewUrl !== formData.logo.logoPreviewUrl

        if (brandId) {
          if (hasBasicInfoChanged) {
            await updateBrandDraft(brandId, {
              name: basicInfoValues.name,
              description: basicInfoValues.description || null
            })
            queryClient.invalidateQueries({ queryKey: QUERY_KEYS.brands.my() })
          }
        } else {
          const brand = await createDraftMutation.mutateAsync({
            name: basicInfoValues.name,
            description: basicInfoValues.description || null
          })
          activeBrandId = brand.brandId
        }

        if (activeBrandId && hasLogoChanged) {
          if (logoValues.logoFile) {
            await updateBrandWithLogo(activeBrandId, logoValues.logoFile)
          } else if (logoValues.logoPreviewUrl === null) {
            await updateBrandWithLogo(activeBrandId, null)
          }
          queryClient.invalidateQueries({ queryKey: QUERY_KEYS.brands.my() })
        }

        setFormData((prev) => ({
          ...prev,
          basicInfo: basicInfoValues,
          logo: logoValues
        }))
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
    [
      brandId,
      formData.basicInfo,
      formData.logo,
      createDraftMutation,
      queryClient
    ]
  )

  const handleDocumentSave = useCallback(
    async (type: BrandDocumentType, item: DocumentUploadItem) => {
      if (!brandId) throw new Error('brandId không tồn tại.')
      setStepError(null)
      try {
        // Lọc deletedIds để gửi lên server
        const retainedIds = item.existingFiles
          .filter((f) => !item.deletedFileIds.includes(f.id))
          .map((f) => f.id)
          
        if (item.hasPersistedDocument) {
          await updateBrandDocument(brandId, type, {
            newFiles: item.files,
            retainedIds: retainedIds,
            deletedIds: item.deletedFileIds,
            note: item.note
          })
        } else {
          await uploadBrandDocument(brandId, type, {
            newFiles: item.files,
            note: item.note
          })
        }

        const updatedBrand = await getMyBrand()
        if (updatedBrand) {
          const documents = mapDocsToFormValues(updatedBrand.documents || [])

          setFormData((prev) => ({
            ...prev,
            documents
          }))
          queryClient.setQueryData(QUERY_KEYS.brands.my(), updatedBrand)
          
          return documents[documentTypeToFormKey[type]]
        }
        return null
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
    [brandId, queryClient]
  )

  const handleDocumentsNext = useCallback(() => {
    setCurrentStep(2) // Chuyển sang bước 3: Review
  }, [])

  const handleFinalSubmit = useCallback(async () => {
    if (!brandId) return
    setStepError(null)
    try {
      await submitBrand(brandId)
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.brands.my() })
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
  }, [brandId, navigate, queryClient])

  const handleBack = useCallback(
    () => setCurrentStep((prev) => Math.max(0, prev - 1)),
    []
  )

  const handleDiscardDraft = useCallback(() => {
    setFormData(defaultFormData)
    setSyncedBrandId(null)
    setCurrentStep(0)
  }, [])

  return {
    brandDetail,
    currentStep,
    brandId,
    formData,
    isLoading: isLoadingBrand,
    stepError,
    handleCreateNew,
    handleBasicInfoNext,
    handleDocumentSave,
    handleDocumentsNext,
    handleFinalSubmit,
    handleBack,
    handleDiscardDraft
  }
}

