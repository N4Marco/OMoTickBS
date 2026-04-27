import { useState, useEffect } from 'react'
import { Alert, Button, Divider } from 'antd'
import DocumentUploader from './DocumentUploader'
import type { ApiError } from '@/lib/axios'
import type { AllDocumentsFormValues } from '@/types/brand.types'

interface Props {
  defaultValues: AllDocumentsFormValues
  onSubmit: (values: AllDocumentsFormValues) => Promise<void>
  onBack: () => void
}

export default function StepAllDocuments({
  defaultValues,
  onSubmit,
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

  const [validationError, setValidationError] = useState<string | null>(null)
  const [serverError, setServerError] = useState<string | null>(null)
  const [isSubmitting, setIsSubmitting] = useState(false)

  const handleSubmit = async () => {
    if (!businessLicense) {
      setValidationError(
        'Vui lòng tải lên Giấy chứng nhận đăng ký doanh nghiệp.'
      )
      return
    }
    if (!filmLicense) {
      setValidationError('Vui lòng tải lên Giấy phép phổ biến phim.')
      return
    }
    if (!trademarkCertificate) {
      setValidationError('Vui lòng tải lên Giấy chứng nhận nhãn hiệu.')
      return
    }
    setValidationError(null)
    setServerError(null)
    setIsSubmitting(true)
    try {
      await onSubmit({ businessLicense, filmLicense, trademarkCertificate })
    } catch (err) {
      const apiErr = err as ApiError
      setServerError(apiErr.userMessage ?? 'Có lỗi xảy ra. Vui lòng thử lại.')
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <div className='mx-auto max-w-lg'>
      <h2 className='mb-1 text-xl font-semibold text-gray-900'>
        Tài liệu pháp lý
      </h2>
      <p className='mb-6 text-sm text-gray-500'>
        Tải lên đầy đủ 3 loại giấy tờ bắt buộc để nộp hồ sơ đăng ký thương hiệu.
      </p>

      {serverError && (
        <Alert className='mb-4' type='error' message={serverError} showIcon />
      )}

      <div className='space-y-6'>
        <DocumentUploader
          label='Giấy chứng nhận ĐKDN *'
          hint='Do cơ quan nhà nước cấp — JPEG, PNG, WebP hoặc PDF, tối đa 10MB'
          value={businessLicense}
          onChange={setBusinessLicense}
        />

        <Divider />

        <DocumentUploader
          label='Giấy phép phổ biến phim *'
          hint='Do Cục Điện ảnh cấp — JPEG, PNG, WebP hoặc PDF, tối đa 10MB'
          value={filmLicense}
          onChange={setFilmLicense}
        />

        <Divider />

        <DocumentUploader
          label='Giấy chứng nhận đăng ký nhãn hiệu *'
          hint='Do Cục Sở hữu trí tuệ cấp — JPEG, PNG, WebP hoặc PDF, tối đa 10MB'
          value={trademarkCertificate}
          onChange={setTrademarkCertificate}
        />
      </div>

      {validationError && (
        <p className='mt-4 text-sm text-red-500'>{validationError}</p>
      )}

      <div className='mt-8 flex justify-between'>
        <Button size='large' onClick={onBack}>
          Quay lại
        </Button>
        <Button
          type='primary'
          size='large'
          loading={isSubmitting}
          onClick={handleSubmit}
        >
          Nộp hồ sơ
        </Button>
      </div>
    </div>
  )
}
