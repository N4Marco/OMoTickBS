import { useEffect, useRef, useState } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Alert, Button, Form, Input } from 'antd'
import { CameraIcon, Trash2Icon } from 'lucide-react'
import { checkBrandName } from '@/api/brand.api'
import { brandBasicInfoSchema, validateLogoFile } from '@/schemas/brand.schema'
import type { BrandBasicInfoValues, BrandLogoValues } from '@/types/brand.types'
import {
  getErrorMessage,
  type ErrorCode
} from '@/constants/error-codes.constants'
import type { ApiError } from '@/lib/axios'

interface Props {
  brandId: string | null
  defaultValues: BrandBasicInfoValues
  defaultLogo: BrandLogoValues
  onNext: (
    basicInfo: BrandBasicInfoValues,
    logo: BrandLogoValues
  ) => Promise<void>
}

export default function StepBasicInfo({
  brandId,
  defaultValues,
  defaultLogo,
  onNext
}: Props) {
  const [nameError, setNameError] = useState<string | null>(null)
  const [serverError, setServerError] = useState<string | null>(null)
  const nameCheckController = useRef<AbortController | null>(null)

  // ── Logo state ────────────────────────────────────────────────────────────
  const [logoFile, setLogoFile] = useState<File | null>(defaultLogo.logoFile)
  const [previewUrl, setPreviewUrl] = useState<string | null>(
    defaultLogo.logoPreviewUrl
  )
  const [fileError, setFileError] = useState<string | null>(null)
  const logoInputRef = useRef<HTMLInputElement>(null)

  const {
    control,
    handleSubmit,
    formState: { errors, isSubmitting }
  } = useForm<BrandBasicInfoValues>({
    resolver: zodResolver(brandBasicInfoSchema),
    values: defaultValues
  })

  useEffect(() => {
    setLogoFile(defaultLogo.logoFile)
    setPreviewUrl(defaultLogo.logoPreviewUrl)
  }, [defaultLogo])

  useEffect(() => {
    return () => {
      nameCheckController.current?.abort()
    }
  }, [])

  const handleNameBlur = async (name: string) => {
    const trimmed = name.trim()
    if (!trimmed || trimmed.length < 2) return

    nameCheckController.current?.abort()
    nameCheckController.current = new AbortController()

    try {
      const { exists } = await checkBrandName(trimmed, brandId)
      setNameError(
        exists ? 'Tên thương hiệu đã tồn tại. Vui lòng chọn tên khác.' : null
      )
    } catch {
      // Không block form nếu check-name lỗi
    }
  }

  const handleLogoChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0]
    if (!file) return
    const err = validateLogoFile(file)
    if (err) {
      setFileError(err)
      return
    }
    setFileError(null)
    setLogoFile(file)
    setPreviewUrl(URL.createObjectURL(file))
  }

  const handleLogoRemove = () => {
    setLogoFile(null)
    setPreviewUrl(null)
    setFileError(null)
    if (logoInputRef.current) logoInputRef.current.value = ''
  }

  const onSubmit = async (values: BrandBasicInfoValues) => {
    if (nameError) return
    setServerError(null)
    try {
      await onNext(values, { logoFile, logoPreviewUrl: previewUrl })
    } catch (err: unknown) {
      const apiErr = err as ApiError
      const code = apiErr?.response?.data?.error?.code as ErrorCode
      setServerError(getErrorMessage(code))
    }
  }

  return (
    <div className='mx-auto max-w-lg'>
      <div className='text-center mb-8'>
        <h2 className='mb-1 text-xl font-semibold text-gray-900'>
          Thông tin thương hiệu
        </h2>
        <p className='text-sm text-gray-500'>
          Nhập tên, mô tả và logo cho chuỗi rạp của bạn.
        </p>
      </div>

      {serverError && (
        <Alert className='mb-4' type='error' message={serverError} showIcon />
      )}

      <form
        onSubmit={handleSubmit(onSubmit)}
        noValidate
        className='flex flex-col gap-6'
      >
        {/* ── Logo upload (Avatar style) ───────────────────────────────────────────────── */}
        <div className='flex flex-col items-center justify-center'>
          <div className='relative group'>
            <div
              className={`flex h-32 w-32 cursor-pointer flex-col items-center justify-center overflow-hidden rounded-full border-2 border-dashed transition-colors ${
                fileError
                  ? 'border-red-300 bg-red-50'
                  : 'border-gray-300 bg-gray-50 hover:border-blue-400 hover:bg-blue-50'
              }`}
              onClick={() => logoInputRef.current?.click()}
            >
              {previewUrl ? (
                <img
                  src={previewUrl}
                  alt='Logo preview'
                  className='h-full w-full object-cover'
                />
              ) : (
                <div className='flex flex-col items-center text-gray-400'>
                  <CameraIcon className='mb-1 h-8 w-8' />
                  <span className='text-[10px] font-medium'>Thêm Logo</span>
                </div>
              )}
            </div>

            {/* Camera overlay on hover for existing image */}
            {previewUrl && (
              <div
                className='absolute inset-0 flex cursor-pointer items-center justify-center rounded-full bg-black/40 opacity-0 transition-opacity group-hover:opacity-100'
                onClick={() => logoInputRef.current?.click()}
              >
                <CameraIcon className='h-8 w-8 text-white' />
              </div>
            )}

            {/* Remove button */}
            {previewUrl && (
              <button
                type='button'
                onClick={(e) => {
                  e.stopPropagation()
                  handleLogoRemove()
                }}
                className='absolute bottom-0 right-0 rounded-full border border-gray-200 bg-white p-1.5 text-gray-500 shadow-sm transition-colors hover:text-red-500'
                aria-label='Xóa logo'
              >
                <Trash2Icon className='h-4 w-4' />
              </button>
            )}
          </div>

          <input
            ref={logoInputRef}
            type='file'
            accept='image/jpeg,image/png,image/webp'
            className='hidden'
            onChange={handleLogoChange}
            aria-label='Chọn file logo'
          />

          {fileError && (
            <p className='mt-2 text-sm text-red-500'>{fileError}</p>
          )}
        </div>

        <Form.Item
          label='Tên thương hiệu'
          required
          layout='vertical'
          className='mb-0'
          validateStatus={errors.name || nameError ? 'error' : ''}
          help={errors.name?.message ?? nameError}
        >
          <Controller
            name='name'
            control={control}
            render={({ field }) => (
              <Input
                {...field}
                placeholder='Ví dụ: CGV Cinemas Việt Nam'
                size='large'
                maxLength={100}
                showCount
                onBlur={(e) => {
                  field.onBlur()
                  handleNameBlur(e.target.value)
                }}
              />
            )}
          />
        </Form.Item>

        <Form.Item
          label='Mô tả'
          layout='vertical'
          className='mb-0'
          validateStatus={errors.description ? 'error' : ''}
          help={errors.description?.message}
        >
          <Controller
            name='description'
            control={control}
            render={({ field }) => (
              <Input.TextArea
                {...field}
                value={field.value ?? ''}
                placeholder='Giới thiệu ngắn về chuỗi rạp...'
                rows={4}
                maxLength={2000}
                showCount
              />
            )}
          />
        </Form.Item>

        <div className='flex justify-end pt-4'>
          <Button
            type='primary'
            htmlType='submit'
            size='large'
            loading={isSubmitting}
            disabled={!!nameError}
          >
            Tiếp theo
          </Button>
        </div>
      </form>
    </div>
  )
}
