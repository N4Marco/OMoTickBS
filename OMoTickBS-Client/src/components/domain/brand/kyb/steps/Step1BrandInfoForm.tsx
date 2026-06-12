import { useEffect, useRef } from 'react'
import { Controller, useForm, useWatch } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Form, Input } from 'antd'
import { brandBasicInfoSchema } from '@/schemas/brand.schema'
import type { BrandBasicInfoValues } from '@/types/brand/brand.form'
import type { BrandKybOwnerResponse } from '@/types/brand/brand.dto'
import { Avatar } from '@/components/ui/Avatar'
import { useFilePreview } from '@/hooks/use-file-preview'

interface Step1BrandInfoFormProps {
  brandDetail: BrandKybOwnerResponse | null
  onSave: (values: BrandBasicInfoValues) => void
  onCheckName: (name: string, brandId: string | null) => Promise<boolean>
  onNext?: () => void
  onValidChange?: (isValid: boolean) => void
}

export function Step1BrandInfoForm({
  brandDetail,
  onSave,
  onCheckName,
  onNext,
  onValidChange
}: Step1BrandInfoFormProps) {
  const {
    control,
    handleSubmit,
    setError,
    clearErrors,
    setValue,
    formState: { errors, isDirty, isValid }
  } = useForm<BrandBasicInfoValues>({
    resolver: zodResolver(brandBasicInfoSchema),
    mode: 'onChange',
    values: {
      name: brandDetail?.name ?? '',
      description: brandDetail?.description ?? '',
      hotline: brandDetail?.hotline ?? '',
      logo: null,
      removeLogo: null
    }
  })
  const isRemoveLogo = useWatch({ control, name: 'removeLogo' })
  const nameCheckController = useRef<AbortController | null>(null)

  // Sync valid state lên parent mỗi khi isValid thay đổi
  useEffect(() => {
    onValidChange?.(isValid)
  }, [isValid, onValidChange])

  // File preview
  const { previewUrl, createPreview, clearPreview } = useFilePreview(
    brandDetail?.logoUrl ?? null
  )

  // LogoSrc = preview nếu có sẵn (của API hoặc objectURL mới), trừ khi bị xoá
  const logoSrc = isRemoveLogo ? undefined : (previewUrl ?? undefined)

  // Cleanup: huỷ pending name-check request khi unmount
  useEffect(() => {
    return () => nameCheckController.current?.abort()
  }, [])

  // Checkname async, có abort trong trường hợp race condition
  const checkNameAvailability = async (name: string): Promise<boolean> => {
    const trimmed = name.trim()
    if (!trimmed || trimmed.length == 0) return true

    nameCheckController.current?.abort()
    nameCheckController.current = new AbortController()

    const exists = await onCheckName(trimmed, brandDetail?.id || '')
    if (exists) {
      setError('name', {
        message: 'Tên thương hiệu đã tồn tại. Vui lòng chọn tên khác.'
      })
      return false
    } else {
      clearErrors('name')
      return true
    }
  }
  const handleNameBlur = async (name: string) => {
    await checkNameAvailability(name)
  }

  // Hàm xử lý thay đổi logo
  const handleLogoChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0]
    if (!file) return

    createPreview(file)

    setValue('logo', file, { shouldValidate: true, shouldDirty: true })
    setValue('removeLogo', null, { shouldDirty: true })
  }

  // Hàm xử lý xóa logo
  const handleLogoRemove = () => {
    clearPreview()
    setValue('logo', null, { shouldValidate: false, shouldDirty: true })
    setValue('removeLogo', true, { shouldDirty: true })
  }

  // Hàm xử lý submit trong trường hợp có giá trị thay đổi (back checking)
  const onSubmit = (values: BrandBasicInfoValues) => {
    if (!isDirty) {
      onNext?.()
    } else {
      onSave(values)
    }
  }

  return (
    <form
      id='brand-info-form'
      onSubmit={handleSubmit(onSubmit)}
      noValidate
      className='flex flex-col gap-6'
    >
      {/* Logo Upload */}
      <div className='flex flex-col items-center justify-center gap-2'>
        <Avatar
          src={logoSrc}
          userName={brandDetail?.name ?? 'Brand'}
          size={120}
          onAvatarChange={handleLogoChange}
          onRemoveAvatar={handleLogoRemove}
        />
        {errors.logo && (
          <p className='mt-2 text-sm text-error-500'>{errors.logo.message}</p>
        )}
      </div>

      <Form.Item
        label='Tên thương hiệu'
        required
        layout='vertical'
        className='mb-0'
        validateStatus={errors.name ? 'error' : ''}
        help={errors.name?.message}
      >
        <Controller
          name='name'
          control={control}
          render={({ field }) => (
            <Input
              {...field}
              placeholder='Ví dụ CGV Cinemas Việt Nam'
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
        label='Hotline / Số điện thoại'
        layout='vertical'
        className='mb-0'
        validateStatus={errors.hotline ? 'error' : ''}
        help={errors.hotline?.message}
      >
        <Controller
          name='hotline'
          control={control}
          render={({ field }) => (
            <Input
              {...field}
              value={field.value ?? ''}
              placeholder='Ví dụ 19001234 hoặc 028xxxx'
              size='large'
              maxLength={20}
              showCount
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
    </form>
  )
}
