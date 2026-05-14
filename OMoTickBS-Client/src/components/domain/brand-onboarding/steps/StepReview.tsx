import { useState } from 'react'
import { Alert, Button, Checkbox, Modal } from 'antd'
import { FileIcon } from 'lucide-react'
import type { DocumentUploadItem } from '@/types/brand.types'
import { getErrorMessage, type ErrorCode } from '@/constants/error-codes.constants'
import type { ApiError } from '@/lib/axios'
import type { OnboardingFormData } from '@/components/domain/brand-onboarding/hooks/use-brand-onboarding'

interface Props {
  formData: OnboardingFormData
  onBack: () => void
  onSubmit: () => Promise<void>
}

export default function StepReview({ formData, onBack, onSubmit }: Props) {
  const [isTermsAccepted, setIsTermsAccepted] = useState(false)
  const [isTermsModalOpen, setIsTermsModalOpen] = useState(false)
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [serverError, setServerError] = useState<string | null>(null)

  const handleFinalSubmit = async () => {
    setServerError(null)
    setIsSubmitting(true)
    try {
      await onSubmit()
    } catch (err: unknown) {
      const apiErr = err as ApiError
      const code = apiErr?.response?.data?.error?.code as ErrorCode
      setServerError(getErrorMessage(code))
    } finally {
      setIsSubmitting(false)
    }
  }

  const renderDocumentItem = (
    label: string,
    item: DocumentUploadItem | null
  ) => {
    if (!item) return null
    const activeExistingFiles = item.existingFiles.filter((f) => !item.deletedFileIds.includes(f.id))
    const hasFiles = activeExistingFiles.length > 0 || item.previewUrls.length > 0

    if (!hasFiles) return null

    return (
      <div className='mb-4 rounded-xl border border-gray-200 bg-gray-50 p-4'>
        <p className='mb-2 text-sm font-semibold text-gray-800'>{label}</p>
        <div className='grid grid-cols-2 gap-3 sm:grid-cols-4'>
          {activeExistingFiles.map((f) => (
            <div
              key={f.id}
              className='relative rounded-lg border border-gray-200 bg-white p-1'
            >
              {f.fileType === 'PDF' ? (
                <div className='flex h-24 w-full items-center justify-center rounded bg-red-50'>
                  <FileIcon className='h-8 w-8 text-red-400' />
                </div>
              ) : (
                <img
                  src={f.fileUrl}
                  alt='existing file'
                  className='h-24 w-full rounded object-cover'
                />
              )}
            </div>
          ))}
          {item.previewUrls.map((url, index) => {
            const isPdf =
              url.toLowerCase().endsWith('.pdf') ||
              item.files[index]?.type === 'application/pdf'
            return (
              <div
                key={index}
                className='relative rounded-lg border border-gray-200 bg-white p-1'
              >
                {isPdf ? (
                  <div className='flex h-24 w-full items-center justify-center rounded bg-red-50'>
                    <FileIcon className='h-8 w-8 text-red-400' />
                  </div>
                ) : (
                  <img
                    src={url}
                    alt={`preview ${index}`}
                    className='h-24 w-full rounded object-cover'
                  />
                )}
              </div>
            )
          })}
        </div>
        {item.note && (
          <p className='mt-2 text-sm text-gray-600 bg-white p-2 rounded-lg border border-gray-100'>
            <strong>Ghi chú:</strong> {item.note}
          </p>
        )}
      </div>
    )
  }

  return (
    <div className='mx-auto max-w-2xl'>
      <h2 className='mb-1 text-xl font-semibold text-gray-900'>
        Kiểm tra thông tin
      </h2>
      <p className='mb-6 text-sm text-gray-500'>
        Vui lòng xem lại các thông tin đã điền trước khi nộp hồ sơ đăng ký.
      </p>

      {serverError && (
        <Alert className='mb-4' type='error' message={serverError} showIcon />
      )}

      <div className='space-y-6'>
        <section>
          <h3 className='mb-3 text-lg font-medium text-gray-800 border-b pb-2'>
            1. Thông tin cơ bản
          </h3>
          <div className='rounded-xl border border-gray-200 bg-white p-5 flex gap-6'>
            <div className='h-24 w-24 shrink-0 rounded-full bg-gray-100 border border-gray-200 overflow-hidden flex items-center justify-center'>
              {formData.logo.logoPreviewUrl ? (
                <img
                  src={formData.logo.logoPreviewUrl}
                  alt='Logo'
                  className='w-full h-full object-cover'
                />
              ) : (
                <span className='text-gray-400 text-xs'>Không có logo</span>
              )}
            </div>
            <div>
              <p className='text-sm text-gray-500'>Tên thương hiệu</p>
              <p className='text-lg font-bold text-gray-900 mb-2'>
                {formData.basicInfo.name}
              </p>
              <p className='text-sm text-gray-500'>Mô tả</p>
              <p className='text-sm text-gray-700 whitespace-pre-wrap'>
                {formData.basicInfo.description || 'Không có mô tả'}
              </p>
            </div>
          </div>
        </section>

        <section>
          <h3 className='mb-3 text-lg font-medium text-gray-800 border-b pb-2'>
            2. Tài liệu pháp lý
          </h3>
          <div className='bg-white p-5 rounded-xl border border-gray-200'>
            {renderDocumentItem(
              'Giấy chứng nhận đăng ký doanh nghiệp',
              formData.documents.businessLicense
            )}
            {renderDocumentItem(
              'Giấy phép phổ biến phim',
              formData.documents.filmLicense
            )}
            {renderDocumentItem(
              'Giấy chứng nhận đăng ký nhãn hiệu',
              formData.documents.trademarkCertificate
            )}
          </div>
        </section>

        <section className='bg-blue-50 p-4 rounded-xl border border-blue-100'>
          <Checkbox
            checked={isTermsAccepted}
            onChange={(e) => setIsTermsAccepted(e.target.checked)}
            className='text-sm text-gray-700'
          >
            Tôi đã đọc và đồng ý với các{' '}
            <span
              className='text-blue-600 font-medium cursor-pointer hover:underline'
              onClick={(e) => {
                e.stopPropagation()
                e.preventDefault()
                setIsTermsModalOpen(true)
              }}
            >
              điều khoản và điều kiện
            </span>{' '}
            của OMoTick.
          </Checkbox>
        </section>
      </div>

      <div className='mt-8 flex justify-between'>
        <Button size='large' onClick={onBack}>
          Quay lại
        </Button>
        <Button
          type='primary'
          size='large'
          loading={isSubmitting}
          disabled={!isTermsAccepted}
          onClick={handleFinalSubmit}
        >
          Nộp hồ sơ
        </Button>
      </div>

      <Modal
        title='Điều khoản và Điều kiện OMoTick'
        open={isTermsModalOpen}
        onOk={() => setIsTermsModalOpen(false)}
        onCancel={() => setIsTermsModalOpen(false)}
        footer={[
          <Button
            key='ok'
            type='primary'
            onClick={() => setIsTermsModalOpen(false)}
          >
            Đã hiểu
          </Button>
        ]}
      >
        <div className='max-h-96 overflow-y-auto pr-2'>
          <h4 className='font-bold mb-2'>1. Chấp thuận điều khoản</h4>
          <p className='text-sm text-gray-600 mb-4'>
            Bằng việc nộp hồ sơ, bạn đồng ý cung cấp thông tin chính xác và chịu
            trách nhiệm trước pháp luật về tính hợp lệ của các tài liệu này.
          </p>
          <h4 className='font-bold mb-2'>2. Trách nhiệm của OMoTick</h4>
          <p className='text-sm text-gray-600 mb-4'>
            Hệ thống OMoTick sẽ bảo mật thông tin của đối tác và chỉ sử dụng cho
            mục đích thẩm định phê duyệt.
          </p>
          <h4 className='font-bold mb-2'>3. Thời gian thẩm định</h4>
          <p className='text-sm text-gray-600'>
            Hồ sơ sẽ được phản hồi trong vòng 3-5 ngày làm việc kể từ khi nộp
            thành công.
          </p>
        </div>
      </Modal>
    </div>
  )
}
