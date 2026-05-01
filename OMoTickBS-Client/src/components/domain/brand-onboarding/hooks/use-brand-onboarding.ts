import { useCallback, useState, useMemo } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  useInfiniteQuery,
  useQuery,
  useMutation,
  useQueryClient
} from '@tanstack/react-query'
import {
  createBrandDraft,
  updateBrandDraft,
  getMyBrands,
  getBrandById,
  submitBrand,
  updateBrandWithLogo,
  uploadBrandDocument
} from '@/api/brand.api'
import { ROUTES } from '@/constants/routes.constants'
import { QUERY_KEYS } from '@/constants/query-keys.constants'
import { useAuthStore, selectIsAuthenticated } from '@/store'
import type {
  AllDocumentsFormValues,
  BrandBasicInfoValues,
  BrandLogoValues,
  BrandDocumentDto,
  DocumentUploadItem,
  BrandDocumentType,
  BrandStatus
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
    previewUrls: doc.fileUrls || [],
    existingFileUrls: doc.fileUrls || [],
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
  const [selectedBrandId, setSelectedBrandId] = useState<
    string | null | undefined
  >(undefined)
  const [formData, setFormData] = useState<OnboardingFormData>(defaultFormData)
  const [statusFilter, setStatusFilter] = useState<BrandStatus | undefined>(
    undefined
  )

  /**
   * 1. Query lấy danh sách thương hiệu của tôi (Infinite Scroll)
   */
  const {
    data: brandsData,
    fetchNextPage: fetchMyBrandsNextPage,
    hasNextPage: hasMore,
    isFetchingNextPage: isFetchingMore,
    isLoading: isLoadingList
  } = useInfiniteQuery({
    queryKey: QUERY_KEYS.brands.my({ status: statusFilter }),
    queryFn: ({ pageParam = 0 }) => getMyBrands(pageParam, 10, statusFilter),
    getNextPageParam: (lastPage) => {
      if (!lastPage) return undefined
      return lastPage.last ? undefined : lastPage.page + 1
    },
    initialPageParam: 0,
    enabled: isAuthenticated
  })

  // Flatten dữ liệu từ các trang vào 1 mảng duy nhất
  const myBrands = useMemo(() => {
    return brandsData?.pages.flatMap((page) => page?.content ?? []) ?? []
  }, [brandsData])

  // Tính toán brandId ngay trong quá trình render
  const brandId =
    selectedBrandId === undefined
      ? myBrands.length > 0
        ? myBrands[myBrands.length - 1].brandId
        : null
      : selectedBrandId

  /**
   * 2. Query lấy chi tiết thương hiệu để điền vào Form
   */
  const { data: brandDetail, isFetching: isFetchingDetail } = useQuery({
    queryKey: QUERY_KEYS.brands.detail(brandId || ''),
    queryFn: async () => {
      if (!brandId) return null
      return await getBrandById(brandId)
    },
    enabled: !!brandId,
    staleTime: 0
  })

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
      // Refresh danh sách khi tạo mới
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.brands.my() })
    }
  })

  // --- Event Handlers ---

  const handleSelectBrand = useCallback((selectedBrandId: string) => {
    setSelectedBrandId(selectedBrandId)
  }, [])

  const handleCreateNew = useCallback(() => {
    setSelectedBrandId(null)
    setSyncedBrandId(null)
    setFormData(defaultFormData)
    setCurrentStep(0)
  }, [])

  const handleBasicInfoNext = useCallback(
    async (
      basicInfoValues: BrandBasicInfoValues,
      logoValues: BrandLogoValues
    ) => {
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
          // Invalidate để cập nhật tên trong list sidebar
          queryClient.invalidateQueries({ queryKey: QUERY_KEYS.brands.my() })
        }
      } else {
        const brand = await createDraftMutation.mutateAsync({
          name: basicInfoValues.name,
          description: basicInfoValues.description || null
        })
        activeBrandId = brand.brandId
        setSelectedBrandId(brand.brandId)
      }

      if (activeBrandId && hasLogoChanged) {
        if (logoValues.logoFile) {
          await updateBrandWithLogo(activeBrandId, logoValues.logoFile)
        } else if (logoValues.logoPreviewUrl === null) {
          await updateBrandWithLogo(activeBrandId, null)
        }
        queryClient.invalidateQueries({
          queryKey: QUERY_KEYS.brands.detail(activeBrandId)
        })
      }

      setFormData((prev) => ({
        ...prev,
        basicInfo: basicInfoValues,
        logo: logoValues
      }))
      setCurrentStep(1)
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

      await uploadBrandDocument(brandId, type, {
        files: item.files,
        existingFileUrls: item.existingFileUrls,
        note: item.note
      })

      const updatedBrand = await getBrandById(brandId)
      const documents = mapDocsToFormValues(updatedBrand.documents || [])

      setFormData((prev) => ({
        ...prev,
        documents
      }))
      queryClient.setQueryData(QUERY_KEYS.brands.detail(brandId), updatedBrand)
      queryClient.invalidateQueries({
        queryKey: QUERY_KEYS.brands.detail(brandId)
      })

      return documents[documentTypeToFormKey[type]]
    },
    [brandId, queryClient]
  )

  const handleDocumentsNext = useCallback(() => {
    setCurrentStep(2) // Chuyển sang bước 3: Review
  }, [])

  const handleFinalSubmit = useCallback(async () => {
    if (!brandId) return
    await submitBrand(brandId)
    queryClient.invalidateQueries({ queryKey: QUERY_KEYS.brands.all })
    navigate(ROUTES.MANAGE.BRAND_ONBOARDING_STATUS)
  }, [brandId, navigate, queryClient])

  const handleBack = useCallback(
    () => setCurrentStep((prev) => Math.max(0, prev - 1)),
    []
  )

  const handleDiscardDraft = useCallback(() => {
    setSelectedBrandId(undefined)
    setSelectedBrandId(null)
    setFormData(defaultFormData)
    setCurrentStep(0)
  }, [])

  return {
    myBrands,
    currentStep,
    brandId,
    formData,
    isLoading: isLoadingList,
    isFetchingDetail,
    statusFilter,
    setStatusFilter,
    fetchMyBrandsNextPage,
    hasMore,
    isFetchingMore,
    handleSelectBrand,
    handleCreateNew,
    handleBasicInfoNext,
    handleDocumentSave,
    handleDocumentsNext,
    handleFinalSubmit,
    handleBack,
    handleDiscardDraft
  }
}
