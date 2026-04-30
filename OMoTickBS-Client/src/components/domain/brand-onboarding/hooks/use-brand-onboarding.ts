import { useCallback, useEffect, useState, useMemo } from 'react'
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
  const [brandId, setBrandId] = useState<string | null>(null)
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

  /**
   * 2. Query lấy chi tiết thương hiệu để điền vào Form
   */
  const { isFetching: isFetchingDetail } = useQuery({
    queryKey: QUERY_KEYS.brands.detail(brandId || ''),
    queryFn: async () => {
      if (!brandId) return null
      const brand = await getBrandById(brandId)

      const docs = brand.documents || []
      const documents = mapDocsToFormValues(docs)

      setFormData({
        basicInfo: {
          name: brand.name,
          description: brand.description ?? ''
        },
        logo: {
          logoFile: null,
          logoPreviewUrl: brand.logoUrl ?? null
        },
        documents
      })

      // Tự động nhảy bước 2 (Tài liệu pháp lý) vì bước 1 (Thông tin cơ bản) đã được lưu thành công trước đó
      setCurrentStep(1)
      return brand
    },
    enabled: !!brandId,
    staleTime: 0 // Luôn lấy mới khi chọn brand khác
  })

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

  /**
   * Tự động chọn thương hiệu đầu tiên (nếu có) khi lần đầu tải trang.
   */
  const [hasAutoSelected, setHasAutoSelected] = useState(false)
  useEffect(() => {
    if (myBrands.length > 0 && !brandId && !isLoadingList && !hasAutoSelected) {
      setBrandId(myBrands[myBrands.length - 1].brandId)
      setHasAutoSelected(true)
    }
  }, [myBrands, brandId, isLoadingList, hasAutoSelected])

  // --- Event Handlers ---

  const handleSelectBrand = useCallback((selectedBrandId: string) => {
    setBrandId(selectedBrandId)
  }, [])

  const handleCreateNew = useCallback(() => {
    setBrandId(null)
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
        setBrandId(brand.brandId)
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
    setBrandId(null)
    setFormData(defaultFormData)
    setCurrentStep(0)
    setHasAutoSelected(false)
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
