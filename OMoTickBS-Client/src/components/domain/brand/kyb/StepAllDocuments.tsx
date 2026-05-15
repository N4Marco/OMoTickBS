import { useState, useEffect } from 'react'
import { Alert, Button, Divider } from 'antd'
import DocumentUploader from './DocumentUploader'
import {
  getErrorMessage,
  type ErrorCode
} from '@/constants/error-codes.constants'
import type { ApiError } from '@/lib/axios'
import type {
  AllDocumentsFormValues,
  DocumentUploadItem,
  BrandDocumentType
} from '@/types/brand.types'

interface Props {
  defaultValues: AllDocumentsFormValues
  onSaveDocument: (
    type: BrandDocumentType,
    item: DocumentUploadItem
  ) => Promise<DocumentUploadItem | null>
  onNext: () => void
  onBack: () => void
}

export default function StepAllDocuments({
  defaultValues,
  onSaveDocument,
  onNext,
  onBack
}: Props) {
  const [businessLicense, setBusinessLicense] = useState(
    defaultValues.businessLicense
  )
  const [filmLicense, setFilmLicense] = useState(defaultValues.filmLicense)
  const [trademarkCertificate, setTrademarkCertificate] = useState(
    defaultValues.trademarkCertificate
  )

  useEffect(() => {
    setBusinessLicense(defaultValues.businessLicense)
    setFilmLicense(defaultValues.filmLicense)
    setTrademarkCertificate(defaultValues.trademarkCertificate)
  }, [defaultValues])

  const [serverError, setServerError] = useState<string | null>(null)

  const handleSaveWrapper = async (
    type: BrandDocumentType,
    item: DocumentUploadItem
  ): Promise<DocumentUploadItem | null> => {
    setServerError(null)
    try {
      return await onSaveDocument(type, item)
    } catch (err: unknown) {
      const apiErr = err as ApiError
      const code = apiErr?.response?.data?.error?.code as ErrorCode
      setServerError(getErrorMessage(code))
      throw err // Rethrow để DocumentUploader biết thao tác thất bại
    }
  }

  const isDocumentSaved = (item: DocumentUploadItem | null) =>
    Boolean(item?.isSaved && item.previewUrls.length > 0)

  const allSaved =
    isDocumentSaved(businessLicense) &&
    isDocumentSaved(filmLicense) &&
    isDocumentSaved(trademarkCertificate)

  return (
    <div className='mx-auto'>
      {serverError && (
        <Alert className='mb-4' type='error' message={serverError} showIcon />
      )}

      <div className='space-y-6'>
        <DocumentUploader
          label='Giấy chứng nhận ĐKDN *'
          hint='Do cơ quan nhà nước cấp — JPEG, PNG, WebP hoặc PDF, tối đa 10MB'
          value={businessLicense}
          onChange={setBusinessLicense}
          maxFiles={2}
          onSave={(item) =>
            handleSaveWrapper('BUSINESS_REGISTRATION_CERTIFICATE', item)
          }
        />

        <Divider />

        <DocumentUploader
          label='Giấy phép phổ biến phim *'
          hint='Do Cục Điện ảnh cấp — JPEG, PNG, WebP hoặc PDF, tối đa 10MB'
          value={filmLicense}
          onChange={setFilmLicense}
          maxFiles={1}
          onSave={(item) => handleSaveWrapper('FILM_SCREENING_LICENSE', item)}
        />

        <Divider />

        <DocumentUploader
          label='Giấy chứng nhận đăng ký nhãn hiệu *'
          hint='Do Cục Sở hữu trí tuệ cấp — JPEG, PNG, WebP hoặc PDF, tối đa 10MB'
          value={trademarkCertificate}
          onChange={setTrademarkCertificate}
          maxFiles={1}
          onSave={(item) => handleSaveWrapper('TRADEMARK_CERTIFICATE', item)}
        />
      </div>

      <div className='mt-8 flex justify-between'>
        <Button size='large' onClick={onBack}>
          Quay lại
        </Button>
        <Button
          type='primary'
          size='large'
          disabled={!allSaved}
          onClick={onNext}
        >
          Tiếp theo
        </Button>
      </div>
    </div>
  )
}
