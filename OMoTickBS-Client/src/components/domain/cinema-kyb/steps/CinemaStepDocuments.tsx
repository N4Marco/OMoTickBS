import { useState, useEffect } from 'react'
import { Alert, Button, Divider } from 'antd'
import { getErrorMessage, type ErrorCode } from '@/constants/error-codes.constants'
import type { ApiError } from '@/lib/axios'
import type { CinemaDocumentsFormValues, CinemaDocumentType } from '@/types/cinema.types'
import type { DocumentUploadItem } from '@/types/brand.types'
import DocumentUploader from '@/components/domain/brand-onboarding/steps/DocumentUploader'

interface Props {
  defaultValues: CinemaDocumentsFormValues
  onSaveDocument: (type: CinemaDocumentType, item: DocumentUploadItem) => Promise<DocumentUploadItem | null>
  onNext: () => void
  onBack: () => void
}

export default function CinemaStepDocuments({
  defaultValues,
  onSaveDocument,
  onNext,
  onBack
}: Props) {
  const [branchBusinessCertificate, setBranchBusinessCertificate] = useState(defaultValues.branchBusinessCertificate)
  const [fireSafetyCertificate, setFireSafetyCertificate] = useState(defaultValues.fireSafetyCertificate)
  const [foodSafetyLicense, setFoodSafetyLicense] = useState(defaultValues.foodSafetyLicense)
  const [premisesLeaseContract, setPremisesLeaseContract] = useState(defaultValues.premisesLeaseContract)
  const [cinemaLocationLicense, setCinemaLocationLicense] = useState(defaultValues.cinemaLocationLicense)
  const [serverError, setServerError] = useState<string | null>(null)

  useEffect(() => {
    setBranchBusinessCertificate(defaultValues.branchBusinessCertificate)
    setFireSafetyCertificate(defaultValues.fireSafetyCertificate)
    setFoodSafetyLicense(defaultValues.foodSafetyLicense)
    setPremisesLeaseContract(defaultValues.premisesLeaseContract)
    setCinemaLocationLicense(defaultValues.cinemaLocationLicense)
  }, [defaultValues])

  const handleSaveWrapper = async (
    type: CinemaDocumentType,
    item: DocumentUploadItem
  ): Promise<DocumentUploadItem | null> => {
    setServerError(null)
    try {
      return await onSaveDocument(type, item)
    } catch (err: unknown) {
      const apiErr = err as ApiError
      const code = apiErr?.response?.data?.error?.code as ErrorCode
      setServerError(getErrorMessage(code))
      throw err
    }
  }

  const isDocumentSaved = (item: DocumentUploadItem | null) => {
    const activeFiles = item
      ? item.existingFiles.filter((f) => !item.deletedFileIds.includes(f.id)).length +
        item.files.length
      : 0
    return Boolean(item?.isSaved && activeFiles > 0)
  }

  // Các tài liệu bắt buộc (*)
  const allRequiredSaved =
    isDocumentSaved(branchBusinessCertificate) &&
    isDocumentSaved(fireSafetyCertificate)

  return (
    <div className='mx-auto'>
      {serverError && (
        <Alert className='mb-4' type='error' message={serverError} showIcon />
      )}

      <div className='space-y-6'>
        <DocumentUploader
          label='Giấy chứng nhận đăng ký kinh doanh chi nhánh *'
          hint='Do Phòng đăng ký kinh doanh cấp — JPEG, PNG, WebP hoặc PDF, tối đa 5MB'
          value={branchBusinessCertificate}
          onChange={setBranchBusinessCertificate}
          maxFiles={3}
          onSave={(item) => handleSaveWrapper('BRANCH_BUSINESS_CERTIFICATE', item)}
        />

        <Divider />

        <DocumentUploader
          label='Giấy chứng nhận PCCC *'
          hint='Do Cảnh sát PCCC cấp — JPEG, PNG, WebP hoặc PDF, tối đa 5MB'
          value={fireSafetyCertificate}
          onChange={setFireSafetyCertificate}
          maxFiles={2}
          onSave={(item) => handleSaveWrapper('FIRE_SAFETY_CERTIFICATE', item)}
        />

        <Divider />

        <DocumentUploader
          label='Giấy phép an toàn thực phẩm'
          hint='Nếu có quầy thức ăn trong rạp — JPEG, PNG, WebP hoặc PDF, tối đa 5MB'
          value={foodSafetyLicense}
          onChange={setFoodSafetyLicense}
          maxFiles={2}
          onSave={(item) => handleSaveWrapper('FOOD_SAFETY_LICENSE', item)}
        />

        <Divider />

        <DocumentUploader
          label='Hợp đồng thuê mặt bằng'
          hint='Hợp đồng thuê địa điểm đặt rạp — JPEG, PNG, WebP hoặc PDF, tối đa 5MB'
          value={premisesLeaseContract}
          onChange={setPremisesLeaseContract}
          maxFiles={5}
          onSave={(item) => handleSaveWrapper('PREMISES_LEASE_CONTRACT', item)}
        />

        <Divider />

        <DocumentUploader
          label='Giấy phép địa điểm rạp chiếu phim'
          hint='Do Cục Điện ảnh cấp cho địa điểm cụ thể — JPEG, PNG, WebP hoặc PDF, tối đa 5MB'
          value={cinemaLocationLicense}
          onChange={setCinemaLocationLicense}
          maxFiles={2}
          onSave={(item) => handleSaveWrapper('CINEMA_LOCATION_LICENSE', item)}
        />
      </div>

      <div className='mt-8 flex justify-between'>
        <Button size='large' onClick={onBack}>
          Quay lại
        </Button>
        <Button
          type='primary'
          size='large'
          disabled={!allRequiredSaved}
          onClick={onNext}
        >
          Tiếp theo
        </Button>
      </div>
    </div>
  )
}
