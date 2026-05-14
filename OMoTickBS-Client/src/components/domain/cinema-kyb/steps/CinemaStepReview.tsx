import { useState } from 'react'
import { Alert, Button, Checkbox, Modal } from 'antd'
import { FileIcon } from 'lucide-react'
import { getErrorMessage, type ErrorCode } from '@/constants/error-codes.constants'
import type { ApiError } from '@/lib/axios'
import type { CinemaOnboardingFormData } from '../hooks/use-cinema-kyb'
import type { DocumentUploadItem } from '@/types/brand.types'

interface Props {
  formData: CinemaOnboardingFormData
  onBack: () => void
  onSubmit: () => Promise<void>
}

export default function CinemaStepReview({ formData, onBack, onSubmit }: Props) {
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

  const renderDocumentItem = (label: string, item: DocumentUploadItem | null) => {
    if (!item) return null
    const activeExistingFiles = item.existingFiles.filter((f) => !item.deletedFileIds.includes(f.id))
    const hasFiles = activeExistingFiles.length > 0 || item.previewUrls.length > 0
    if (!hasFiles) return null

    return (
      <div className='mb-4 rounded-xl border border-gray-200 bg-gray-50 p-4'>
        <p className='mb-2 text-sm font-semibold text-gray-800'>{label}</p>
        <div className='grid grid-cols-2 gap-3 sm:grid-cols-4'>
          {activeExistingFiles.map((f) => (
            <div key={f.id} className='rounded-lg border border-gray-200 bg-white p-1'>
              {f.fileType === 'PDF' ? (
                <div className='flex h-24 w-full items-center justify-center rounded bg-red-50'>
                  <FileIcon className='h-8 w-8 text-red-400' />
                </div>
              ) : (
                <img src={f.fileUrl} alt='existing' className='h-24 w-full rounded object-cover' />
              )}
            </div>
          ))}
          {item.previewUrls.map((url, index) => {
            const isPdf =
              url.toLowerCase().endsWith('.pdf') ||
              item.files[index]?.type === 'application/pdf'
            return (
              <div key={index} className='rounded-lg border border-gray-200 bg-white p-1'>
                {isPdf ? (
                  <div className='flex h-24 w-full items-center justify-center rounded bg-red-50'>
                    <FileIcon className='h-8 w-8 text-red-400' />
                  </div>
                ) : (
                  <img src={url} alt={`preview ${index}`} className='h-24 w-full rounded object-cover' />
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
      <h2 className='mb-1 text-xl font-semibold text-gray-900'>Kiểm tra thông tin rạp</h2>
      <p className='mb-6 text-sm text-gray-500'>
        Vui lòng xem lại trước khi nộp hồ sơ đăng ký rạp chiếu phim.
      </p>

      {serverError && (
        <Alert className='mb-4' type='error' message={serverError} showIcon />
      )}

      <div className='space-y-6'>
        <section>
          <h3 className='mb-3 text-lg font-medium text-gray-800 border-b pb-2'>
            1. Thông tin cơ bản
          </h3>
          <div className='rounded-xl border border-gray-200 bg-white p-5 space-y-2'>
            <div>
              <p className='text-xs text-gray-400'>Tên rạp</p>
              <p className='text-base font-bold text-gray-900'>{formData.basicInfo.name}</p>
            </div>
            <div>
              <p className='text-xs text-gray-400'>Địa chỉ</p>
              <p className='text-sm text-gray-700'>{formData.basicInfo.address}</p>
            </div>
            <div>
              <p className='text-xs text-gray-400'>Tỉnh / Thành phố</p>
              <p className='text-sm text-gray-700'>{formData.basicInfo.provinceName}</p>
            </div>
            <div className='flex gap-6'>
              <div>
                <p className='text-xs text-gray-400'>Vĩ độ</p>
                <p className='text-sm text-gray-700'>{formData.basicInfo.lat}</p>
              </div>
              <div>
                <p className='text-xs text-gray-400'>Kinh độ</p>
                <p className='text-sm text-gray-700'>{formData.basicInfo.longitude}</p>
              </div>
            </div>
          </div>
        </section>

        <section>
          <h3 className='mb-3 text-lg font-medium text-gray-800 border-b pb-2'>
            2. Tài liệu pháp lý
          </h3>
          <div className='bg-white p-5 rounded-xl border border-gray-200'>
            {renderDocumentItem('Giấy CN đăng ký kinh doanh chi nhánh', formData.documents.branchBusinessCertificate)}
            {renderDocumentItem('Giấy chứng nhận PCCC', formData.documents.fireSafetyCertificate)}
            {renderDocumentItem('Giấy phép an toàn thực phẩm', formData.documents.foodSafetyLicense)}
            {renderDocumentItem('Hợp đồng thuê mặt bằng', formData.documents.premisesLeaseContract)}
            {renderDocumentItem('Giấy phép địa điểm rạp chiếu phim', formData.documents.cinemaLocationLicense)}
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
        <Button size='large' onClick={onBack}>Quay lại</Button>
        <Button
          type='primary'
          size='large'
          loading={isSubmitting}
          disabled={!isTermsAccepted}
          onClick={handleFinalSubmit}
        >
          Nộp hồ sơ rạp
        </Button>
      </div>

      <Modal
        title='Điều khoản và Điều kiện OMoTick'
        open={isTermsModalOpen}
        onOk={() => setIsTermsModalOpen(false)}
        onCancel={() => setIsTermsModalOpen(false)}
        footer={[
          <Button key='ok' type='primary' onClick={() => setIsTermsModalOpen(false)}>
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
            Hồ sơ sẽ được phản hồi trong vòng 3-5 ngày làm việc kể từ khi nộp thành công.
          </p>
        </div>
      </Modal>
    </div>
  )
}
