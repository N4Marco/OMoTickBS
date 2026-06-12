import { useState, useEffect } from 'react'
import { toast } from '@/lib/toast'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import {
  getMyBrand,
  createBrandDraft,
  updateBrandDraft,
  checkBrandName,
  uploadBrandDocument,
  updateBrandDocument,
  submitBrand
} from '@/api/brand.api'
import {
  createCinemaDraft,
  updateCinemaDraft,
  uploadCinemaDocuments,
  updateCinemaDocument
} from '@/api/cinema.api'
import { QUERY_KEYS } from '@/constants/query-keys.constants'
import type {
  BrandBasicInfoValues,
  DocumentUploadItem
} from '@/types/brand/brand.form'
import type {
  BrandDocKybUpdateResponse,
  BrandDocumentType,
  BrandKybOwnerResponse
} from '@/types/brand/brand.dto'
import type { CinemaBasicInfoValues } from '@/types/cinema/cinema.form'
import type {
  CinemaDocKybUpdateResponse,
  CinemaDocKybUploadResponse,
  CinemaDocumentType,
  CinemaKybOwnerDetailResponse
} from '@/types/cinema/cinema.dto'
import { type ApiError } from '@/lib/error-handler'
import { useError } from '@/hooks/use-error'
import { useAuth } from '@/components/domain/auth/hooks/useAuth'

export function useBrandKybOwner() {
  const queryClient = useQueryClient()
  const { isAuthenticated } = useAuth()
  const { handleError } = useError()

  // Query lấy detail với error handle nếu có lỗi
  const {
    data: brandDetail,
    isLoading: isLoadingBrand,
    error: brandDetailError
  } = useQuery<BrandKybOwnerResponse | null, ApiError>({
    queryKey: QUERY_KEYS.brands.my(),
    queryFn: getMyBrand,
    staleTime: 5 * 60 * 1000,
    enabled: isAuthenticated
  })
  useEffect(() => {
    if (brandDetailError) handleError(brandDetailError)
  }, [brandDetailError, handleError])

  // Xử lý step prev/next. Đối với step 0 và 2 lấy từ useForm để check các trường bắt buộc
  // Còn step 1 3 lấy từ dữ liệu trả về có đủ 3 trường hay chưa.
  const [currentStep, setCurrentStep] = useState(0)
  const [isStep0FormValid, setIsStep0FormValid] = useState(false)
  const [isStep2FormValid, setIsStep2FormValid] = useState(false)
  const [isTermsAccepted, setIsTermsAccepted] = useState(false)

  // Các hàm dùng chung để xét trạng thái brand, cinema, docs
  const hasBrandDoc = (type: string) => {
    const doc = brandDetail?.documents?.find((d) => d.documentType === type)
    return Boolean(doc && doc.medias && doc.medias.length > 0)
  }
  const hasStep1Completed =
    hasBrandDoc('BUSINESS_REGISTRATION_CERTIFICATE') &&
    hasBrandDoc('FILM_SCREENING_LICENSE') &&
    hasBrandDoc('TRADEMARK_CERTIFICATE')
  const hasCinemaDoc = (type: string) => {
    const doc = brandDetail?.primaryCinema?.documents?.find(
      (d) => d.documentType === type
    )
    return Boolean(doc && doc.medias && doc.medias.length > 0)
  }
  const hasStep3Completed =
    hasCinemaDoc('BRANCH_BUSINESS_CERTIFICATE') &&
    hasCinemaDoc('FIRE_SAFETY_CERTIFICATE')

  // Xử lý initial step
  const [prevBrandId, setPrevBrandId] = useState<string | undefined>(undefined)
  if (brandDetail && brandDetail.id !== prevBrandId) {
    setPrevBrandId(brandDetail.id)
    let initialStep = 0
    if (brandDetail.status === 'PENDING') {
      initialStep = 4
    } else if (!hasStep1Completed) {
      initialStep = 1
    } else if (!brandDetail.primaryCinema) {
      initialStep = 2
    } else if (!hasStep3Completed) {
      initialStep = 3
    } else {
      initialStep = 4
    }
    setCurrentStep(initialStep)
  }

  const isStepValid = (() => {
    switch (currentStep) {
      case 0:
        return isStep0FormValid
      case 1:
        return hasStep1Completed
      case 2:
        return isStep2FormValid
      case 3:
        return hasStep3Completed
      case 4:
        return isTermsAccepted
      default:
        return false
    }
  })()

  // Xử lý currentStep với các action back và next
  const handleBack = () => {
    setCurrentStep((prev) => Math.max(0, prev - 1))
  }
  const handleNext = () => {
    if (isStepValid) {
      setCurrentStep((prev) => Math.min(4, prev + 1))
    }
  }

  // ─── Step 1: Brand Info Mutations ──────────────────────────────────────────

  // Hàm xử lý thao tác check name
  const handleCheckBrandName = async (
    name: string,
    currentBrandId: string | null
  ): Promise<boolean> => {
    const result = await checkBrandName(name, currentBrandId)
    return result.exists
  }

  // Mutation xử lý tạo draft cho brand info
  const createBrandDraftMutation = useMutation({
    mutationFn: (data: { values: BrandBasicInfoValues; file: File | null }) => {
      const { name, description, hotline } = data.values
      return createBrandDraft({ name, description, hotline }, data.file)
    },
    onSuccess: (res) => {
      queryClient.setQueryData(QUERY_KEYS.brands.my(), res)
      handleNext()
    },
    onError: handleError
  })

  // Mutation xử lý update draft cho brand info
  const updateBrandDraftMutation = useMutation({
    mutationFn: (data: {
      id: string
      values: BrandBasicInfoValues
      file: File | null
    }) => {
      const { name, description, hotline, removeLogo } = data.values
      return updateBrandDraft(
        data.id,
        {
          name,
          description,
          hotline,
          removeLogo: removeLogo ?? undefined
        },
        data.file
      )
    },
    onSuccess: (res) => {
      queryClient.setQueryData(
        QUERY_KEYS.brands.my(),
        (oldData: BrandKybOwnerResponse) => {
          return {
            ...oldData,
            ...res
          }
        }
      )
      handleNext()
    },
    onError: handleError
  })

  // Hàm gọi mutation tạo draft cho brand info
  const handleSaveBrandDraft = (values: BrandBasicInfoValues) => {
    const logoFile = values.logo ?? null
    if (brandDetail?.id) {
      updateBrandDraftMutation.mutate({
        id: brandDetail.id,
        values: { ...values },
        file: logoFile
      })
    } else {
      createBrandDraftMutation.mutate({ values, file: logoFile })
    }
  }

  // ─── Step 2: Brand Document Mutations ──────────────────────────────────────

  // Mutation lưu brand doc
  const saveBrandDocMutation = useMutation({
    mutationFn: async ({
      fileType,
      item
    }: {
      fileType: BrandDocumentType
      item: DocumentUploadItem
    }) => {
      const retainedIds = item.existingFiles
        .filter((f) => !item.deletedFileIds.includes(f.id))
        .map((f) => f.id)

      let apiResponse: BrandDocKybUpdateResponse | null
      const exists = brandDetail?.documents?.some(
        (d) => d.documentType === fileType
      )
      if (exists) {
        apiResponse = await updateBrandDocument(
          brandDetail?.id || '',
          fileType,
          {
            newFiles: item.files,
            retainedIds,
            deletedIds: item.deletedFileIds,
            note: item.note,
            documentNumber: item.documentNumber,
            legalRepresentativeName: item.legalRepresentativeName,
            issueDate: item.issueDate,
            expiryDate: item.expiryDate
          }
        )
      } else {
        apiResponse = await uploadBrandDocument(
          brandDetail?.id || '',
          fileType,
          {
            newFiles: item.files,
            note: item.note,
            documentNumber: item.documentNumber,
            legalRepresentativeName: item.legalRepresentativeName,
            issueDate: item.issueDate,
            expiryDate: item.expiryDate
          }
        )
      }
      return { fileType, item, updatedDocs: apiResponse }
    },
    onSuccess: (data) => {
      queryClient.setQueryData(
        QUERY_KEYS.brands.my(),
        (old: BrandKybOwnerResponse) =>
          updateBrandDocsCacheHelper(old, data.fileType, data.updatedDocs)
      )
    },
    onError: handleError
  })

  // Hàm gọi mutation lưu brand doc
  const handleSaveBrandDocument = async (
    fileType: BrandDocumentType,
    item: DocumentUploadItem
  ): Promise<DocumentUploadItem | null> => {
    const result = await saveBrandDocMutation.mutateAsync({ fileType, item })
    const updatedDocs = result.updatedDocs
    if (!updatedDocs) {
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
      existingFiles: updatedDocs.medias ?? [],
      deletedFileIds: [],
      note: updatedDocs.documentNote ?? '',
      documentNumber: updatedDocs.documentNumber ?? '',
      legalRepresentativeName: updatedDocs.legalRepresentativeName ?? '',
      issueDate: updatedDocs.issueDate ?? '',
      expiryDate: updatedDocs.expiryDate ?? ''
    }
  }

  // ─── Step 3: Cinema Info Mutations ─────────────────────────────────────────

  // Mutation tạo cinema draft info
  const createCinemaDraftMutation = useMutation({
    mutationFn: (values: CinemaBasicInfoValues) => {
      const { sameAsBrand, logoFile, ...rest } = values
      return createCinemaDraft(
        brandDetail?.id || '',
        rest,
        sameAsBrand,
        logoFile ?? undefined
      )
    },
    onSuccess: (res) => {
      queryClient.setQueryData(
        QUERY_KEYS.brands.my(),
        (oldBrandData: BrandKybOwnerResponse) => {
          if (!oldBrandData) return oldBrandData
          return {
            ...oldBrandData,
            primaryCinema: res
          }
        }
      )
      handleNext()
    },
    onError: handleError
  })

  // Mutation update cinema info
  const updateCinemaDraftMutation = useMutation({
    mutationFn: (values: CinemaBasicInfoValues) => {
      const { logoFile, sameAsBrand, removeLogo, ...rest } = values
      return updateCinemaDraft(brandDetail?.primaryCinema?.id || '', {
        ...rest,
        sameAsBrand,
        removeLogo: removeLogo ?? undefined,
        logo: logoFile
      })
    },
    onSuccess: (res) => {
      queryClient.setQueryData(
        QUERY_KEYS.brands.my(),
        (oldBrandData: BrandKybOwnerResponse) => {
          if (!oldBrandData) return oldBrandData
          return {
            ...oldBrandData,
            primaryCinema: {
              ...oldBrandData.primaryCinema,
              ...res
            }
          }
        }
      )
      if (brandDetail?.primaryCinema?.id) {
        queryClient.setQueryData(
          QUERY_KEYS.cinemas.detail(brandDetail.primaryCinema.id),
          (oldCinemaData: CinemaKybOwnerDetailResponse) => {
            if (!oldCinemaData) return oldCinemaData
            return {
              ...oldCinemaData,
              ...res
            }
          }
        )
      }
      handleNext()
    },
    onError: handleError
  })

  // Hàm xử lý tạo hoặc update cinema info
  const handleSaveCinemaDraft = (values: CinemaBasicInfoValues) => {
    if (brandDetail?.primaryCinema?.id) {
      updateCinemaDraftMutation.mutate(values)
    } else {
      createCinemaDraftMutation.mutate(values)
    }
  }

  // ─── Step 4: Cinema Document Mutations ─────────────────────────────────────

  // Mutation xử lý lưu cinema docs
  const saveCinemaDocMutation = useMutation({
    mutationFn: async ({
      fileType,
      item
    }: {
      fileType: CinemaDocumentType
      item: DocumentUploadItem
    }) => {
      const retainedIds = item.existingFiles
        .filter((f) => !item.deletedFileIds.includes(f.id))
        .map((f) => f.id)

      let apiResponse:
        | CinemaDocKybUpdateResponse
        | CinemaDocKybUploadResponse
        | null
      const exists = brandDetail?.primaryCinema?.documents?.some(
        (d) => d.documentType === fileType
      )
      if (exists) {
        apiResponse = await updateCinemaDocument(
          brandDetail?.primaryCinema?.id || '',
          fileType,
          {
            newFiles: item.files,
            retainedIds,
            deletedIds: item.deletedFileIds,
            note: item.note,
            documentNumber: item.documentNumber,
            legalRepresentativeName: item.legalRepresentativeName,
            issueDate: item.issueDate,
            expiryDate: item.expiryDate
          }
        )
      } else {
        apiResponse = await uploadCinemaDocuments(
          brandDetail?.primaryCinema?.id || '',
          fileType,
          {
            files: item.files,
            note: item.note,
            documentNumber: item.documentNumber,
            legalRepresentativeName: item.legalRepresentativeName,
            issueDate: item.issueDate,
            expiryDate: item.expiryDate
          }
        )
      }
      return { fileType, item, updatedDocs: apiResponse }
    },
    onSuccess: (data) => {
      queryClient.setQueryData(
        QUERY_KEYS.brands.my(),
        (old: BrandKybOwnerResponse) =>
          updateCinemaDocsCacheHelper(old, data.fileType, data.updatedDocs)
      )

      if (brandDetail?.primaryCinema?.id) {
        queryClient.setQueryData(
          QUERY_KEYS.cinemas.detail(brandDetail.primaryCinema.id),
          (old: CinemaKybOwnerDetailResponse) =>
            updateCinemaDetailDocsCacheHelper(
              old,
              data.fileType,
              data.updatedDocs
            )
        )
      }
    },
    onError: handleError
  })

  // Hàm gọi mutation lưu cinema doc
  const handleSaveCinemaDocument = async (
    fileType: CinemaDocumentType,
    item: DocumentUploadItem
  ): Promise<DocumentUploadItem | null> => {
    const result = await saveCinemaDocMutation.mutateAsync({ fileType, item })
    const updatedDocs = result.updatedDocs
    if (!updatedDocs) {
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
      existingFiles: updatedDocs.medias ?? [],
      deletedFileIds: [],
      note: updatedDocs.documentNote ?? '',
      documentNumber: updatedDocs.documentNumber ?? '',
      legalRepresentativeName: updatedDocs.legalRepresentativeName ?? '',
      issueDate: updatedDocs.issueDate ?? '',
      expiryDate: updatedDocs.expiryDate ?? ''
    }
  }

  // ─── Step 5: Final Submit ──────────────────────────────────────────────────

  // Mutation xử lý submit brand info
  const submitAllMutation = useMutation({
    mutationFn: () => submitBrand(brandDetail?.id || ''),
    onSuccess: (res) => {
      toast.success('Nộp hồ sơ đăng ký thành công!')
      queryClient.setQueryData(
        QUERY_KEYS.brands.my(),
        (old: BrandKybOwnerResponse) => {
          if (!old) return old
          return {
            ...old,
            status: res.status,
            submittedAt: res.submittedAt
          }
        }
      )
    },
    onError: handleError
  })

  // Hàm gọi mutation final submit
  const handleFinalSubmit = () => {
    submitAllMutation.mutate()
  }

  return {
    currentStep,
    isStepValid,
    isTermsAccepted,
    setIsTermsAccepted,
    setIsStep0FormValid,
    setIsStep2FormValid,
    brandDetail: brandDetail ?? null,
    isLoading: isLoadingBrand,
    handleBack,
    handleNext,
    handleCheckBrandName,

    handleSaveBrandDraft,
    isSavingBrandDraft:
      createBrandDraftMutation.isPending || updateBrandDraftMutation.isPending,

    handleSaveBrandDocument,
    isSavingBrandDoc: saveBrandDocMutation.isPending,

    handleSaveCinemaDraft,
    isSavingCinemaDraft:
      createCinemaDraftMutation.isPending ||
      updateCinemaDraftMutation.isPending,

    handleSaveCinemaDocument,
    isSavingCinemaDoc: saveCinemaDocMutation.isPending,

    handleFinalSubmit,
    isSubmittingFinal: submitAllMutation.isPending
  }
}

// ─── Pure Helper Functions ───────────────────────────────────────────────────

function updateBrandDocsCacheHelper(
  oldBrandData: BrandKybOwnerResponse | null | undefined,
  fileType: BrandDocumentType,
  updatedDocsRes: BrandDocKybUpdateResponse | null
): BrandKybOwnerResponse | null | undefined {
  if (!oldBrandData) return oldBrandData

  let updatedDocs
  if (!updatedDocsRes) {
    updatedDocs = (oldBrandData.documents ?? []).filter(
      (d) => d.documentType !== fileType
    )
  } else {
    const exists = oldBrandData.documents?.some(
      (d) => d.documentType === fileType
    )
    if (exists) {
      updatedDocs = oldBrandData.documents.map((d) => {
        if (d.documentType === fileType) {
          return {
            ...d,
            ...updatedDocsRes
          }
        }
        return d
      })
    } else {
      updatedDocs = [
        ...(oldBrandData.documents ?? []),
        {
          id: '',
          documentType: fileType,
          verificationStatus: 'DRAFT' as const,
          ...updatedDocsRes
        }
      ]
    }
  }

  return {
    ...oldBrandData,
    documents: updatedDocs
  }
}

function updateCinemaDocsCacheHelper(
  oldBrandData: BrandKybOwnerResponse | null | undefined,
  fileType: CinemaDocumentType,
  updatedDocsRes: CinemaDocKybUpdateResponse | CinemaDocKybUploadResponse | null
): BrandKybOwnerResponse | null | undefined {
  if (!oldBrandData || !oldBrandData.primaryCinema) return oldBrandData

  const primaryCinema = oldBrandData.primaryCinema
  let updatedDocs

  if (!updatedDocsRes) {
    updatedDocs = (primaryCinema.documents ?? []).filter(
      (d) => d.documentType !== fileType
    )
  } else {
    const exists = (primaryCinema.documents ?? []).some(
      (d) => d.documentType === fileType
    )

    if (exists) {
      updatedDocs = (primaryCinema.documents ?? []).map((d) => {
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
        ...(primaryCinema.documents ?? []),
        {
          id: '',
          documentType: fileType,
          verificationStatus: 'DRAFT' as const,
          ...updatedDocsRes,
          documentNote: updatedDocsRes.documentNote ?? ''
        }
      ]
    }
  }

  return {
    ...oldBrandData,
    primaryCinema: {
      ...primaryCinema,
      documents: updatedDocs
    }
  }
}

function updateCinemaDetailDocsCacheHelper(
  oldCinemaData: CinemaKybOwnerDetailResponse | undefined,
  fileType: CinemaDocumentType,
  updatedDocsRes: CinemaDocKybUpdateResponse | CinemaDocKybUploadResponse | null
): CinemaKybOwnerDetailResponse | undefined {
  if (!oldCinemaData) return oldCinemaData

  let updatedDocs

  if (!updatedDocsRes) {
    updatedDocs = (oldCinemaData.documents ?? []).filter(
      (d) => d.documentType !== fileType
    )
  } else {
    const exists = (oldCinemaData.documents ?? []).some(
      (d) => d.documentType === fileType
    )

    if (exists) {
      updatedDocs = (oldCinemaData.documents ?? []).map((d) => {
        if (d.documentType === fileType) {
          return {
            ...d,
            ...updatedDocsRes,
            documentNote: updatedDocsRes.documentNote ?? '',
            medias: (updatedDocsRes.medias ?? []).map((m) => ({
              id: m.id,
              fileUrl: m.fileUrl,
              fileType: m.fileType
            }))
          }
        }
        return d
      })
    } else {
      updatedDocs = [
        ...(oldCinemaData.documents ?? []),
        {
          id: '',
          documentType: fileType,
          ...updatedDocsRes,
          documentNote: updatedDocsRes.documentNote ?? '',
          medias: (updatedDocsRes.medias ?? []).map((m) => ({
            id: m.id,
            fileUrl: m.fileUrl,
            fileType: m.fileType
          }))
        }
      ]
    }
  }

  return {
    ...oldCinemaData,
    documents: updatedDocs
  }
}
