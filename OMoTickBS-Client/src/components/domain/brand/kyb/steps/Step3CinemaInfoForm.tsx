import { useState, useEffect } from 'react'
import { Controller, useForm, useWatch } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Form, Input, Switch } from 'antd'
import {
  Marker,
  type MapMouseEvent,
  type ViewStateChangeEvent
} from 'react-map-gl/mapbox'
import { MapPin } from 'lucide-react'
import { MapboxMap } from '@/components/layout/MapboxMap'
import { useFilePreview } from '@/hooks/use-file-preview'
import { cinemaBasicInfoSchema } from '@/schemas/cinema.schema'
import type { CinemaBasicInfoValues } from '@/types/cinema/cinema.form'
import type { BOPrimaryCinemaDto } from '@/types/brand/brand.dto'
import { DEFAULT_LOCATION } from '@/constants/locations.constants'
import { Avatar } from '@/components/ui/Avatar'

interface Step3CinemaInfoFormProps {
  brandLogoUrl: string | null
  cinemaDetail: BOPrimaryCinemaDto | null
  onSave: (values: CinemaBasicInfoValues) => void
  onNext?: () => void
  onValidChange?: (isValid: boolean) => void
}

export function Step3CinemaInfoForm({
  brandLogoUrl,
  cinemaDetail,
  onSave,
  onNext,
  onValidChange
}: Step3CinemaInfoFormProps) {
  const {
    control,
    handleSubmit,
    setValue,
    register,
    formState: { errors, isDirty, isValid }
  } = useForm<CinemaBasicInfoValues>({
    resolver: zodResolver(cinemaBasicInfoSchema),
    mode: 'onChange',
    values: {
      name: cinemaDetail?.name ?? '',
      address: cinemaDetail?.address ?? '',
      provinceName: cinemaDetail?.provinceName ?? '',
      lat: cinemaDetail?.lat ?? 0,
      lng: cinemaDetail?.lng ?? 0,
      hotline: cinemaDetail?.hotline ?? '',
      description: cinemaDetail?.description ?? '',
      sameAsBrand: cinemaDetail?.logoUrl == brandLogoUrl,
      logoFile: null
    }
  })

  // Sync valid state lên parent mỗi khi isValid thay đổi
  useEffect(() => {
    onValidChange?.(isValid)
  }, [isValid, onValidChange])

  const lat = useWatch({ control, name: 'lat' })
  const lng = useWatch({ control, name: 'lng' })
  const sameAsBrand = useWatch({ control, name: 'sameAsBrand' })
  const cinemaName = useWatch({ control, name: 'name' }) || 'Cinema'

  // Mặc định góc nhìn bản đồ ở địa điểm mặc định nếu chưa có tọa độ
  const [viewState, setViewState] = useState({
    latitude: lat == 0 ? DEFAULT_LOCATION.lat : lat,
    longitude: lng == 0 ? DEFAULT_LOCATION.lng : lng,
    zoom: 15
  })

  // Hàm xử lý khi click vào vị trí trên bản đồ
  const handleMapClick = (evt: MapMouseEvent) => {
    const { lat: clickLat, lng: clickLng } = evt.lngLat
    setValue('lat', clickLat, { shouldValidate: true, shouldDirty: true })
    setValue('lng', clickLng, { shouldValidate: true, shouldDirty: true })
  }

  // Hàm xử lý khi người dùng chọn option trong danh sách search
  const handleSearchSelect = (
    clickLat: number,
    clickLng: number,
    address: string,
    provinceName: string
  ) => {
    setValue('lat', clickLat, { shouldValidate: true, shouldDirty: true })
    setValue('lng', clickLng, { shouldValidate: true, shouldDirty: true })
    setValue('address', address, { shouldValidate: true, shouldDirty: true })
    setValue('provinceName', provinceName, {
      shouldValidate: true,
      shouldDirty: true
    })
    setViewState((prev) => ({
      ...prev,
      latitude: clickLat,
      longitude: clickLng,
      zoom: 15
    }))
  }

  const { previewUrl, createPreview, setExternalUrl } = useFilePreview(
    cinemaDetail?.logoUrl ?? null
  )

  // Xử lý logo thay đổi
  const handleLogoFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0] ?? null
    setValue('logoFile', file, { shouldValidate: true, shouldDirty: true })
    if (file) {
      createPreview(file)
      setValue('sameAsBrand', false, { shouldDirty: true })
      setValue('removeLogo', false, { shouldDirty: true })
    } else {
      setExternalUrl(cinemaDetail?.logoUrl ?? null)
    }
  }

  // Xử lý xóa file
  const handleRemoveAvatar = () => {
    setValue('logoFile', null, { shouldValidate: true, shouldDirty: true })
    setValue('sameAsBrand', false, { shouldDirty: true })
    setValue('removeLogo', true, { shouldDirty: true })
    setExternalUrl(null)
  }

  // Hàm xử lý submit, nếu có thay đổi giá trị mới gửi request
  const onSubmit = (values: CinemaBasicInfoValues) => {
    if (!isDirty) {
      onNext?.()
    } else {
      onSave(values)
    }
  }

  return (
    <div>
      <form
        id='cinema-info-form'
        onSubmit={handleSubmit(onSubmit)}
        noValidate
        className='grid grid-cols-1 md:grid-cols-2 gap-8'
      >
        {/* Cột trái: Form thông tin nhập liệu */}
        <div className='flex flex-col'>
          {/* Chọn avatar */}
          <div className='mb-4 p-4 rounded-sm  border border-border shadow-xs'>
            <div className='flex items-center justify-between mb-2'>
              <p className='text-sm font-medium text-text'>
                Logo rạp chiếu phim
              </p>
              {brandLogoUrl && (
                <div className='flex items-center gap-2'>
                  <span className='text-xs text-text-muted'>
                    Dùng logo thương hiệu
                  </span>
                  <Controller
                    name='sameAsBrand'
                    control={control}
                    render={({ field }) => (
                      <Switch
                        checked={field.value}
                        onChange={(checked) => {
                          field.onChange(checked)
                          if (checked) {
                            setExternalUrl(brandLogoUrl)
                            setValue('logoFile', null, { shouldDirty: true })
                            setValue('removeLogo', false, { shouldDirty: true })
                          } else {
                            setExternalUrl(null)
                          }
                        }}
                        size='small'
                      />
                    )}
                  />
                </div>
              )}
            </div>

            <div className='flex items-center gap-4'>
              <Avatar
                src={previewUrl}
                userName={cinemaName}
                size={80}
                onAvatarChange={handleLogoFileChange}
                onRemoveAvatar={handleRemoveAvatar}
              />

              {sameAsBrand && brandLogoUrl ? (
                <p className='text-xs text-text-muted'>
                  Đang sử dụng logo thương hiệu.
                </p>
              ) : (
                <div className='flex-1'>
                  {errors.logoFile && (
                    <p className='mt-1.5 text-xs text-error-500'>
                      {errors.logoFile.message}
                    </p>
                  )}
                </div>
              )}
            </div>
          </div>

          <Form.Item
            label='Tên rạp'
            required
            layout='vertical'
            className='mb-2!'
            validateStatus={errors.name ? 'error' : ''}
            help={errors.name?.message}
          >
            <Controller
              name='name'
              control={control}
              render={({ field }) => (
                <Input
                  {...field}
                  placeholder='Ví dụ: CGV Vincom Bà Triệu'
                  size='large'
                  maxLength={100}
                  showCount
                />
              )}
            />
          </Form.Item>

          <Form.Item
            label='Hotline'
            required
            layout='vertical'
            className='mb-2!'
            validateStatus={errors.hotline ? 'error' : ''}
            help={errors.hotline?.message}
          >
            <Controller
              name='hotline'
              control={control}
              render={({ field }) => (
                <Input
                  {...field}
                  placeholder='Ví dụ: 0987654321'
                  size='large'
                  maxLength={20}
                />
              )}
            />
          </Form.Item>

          <Form.Item
            label='Địa chỉ'
            required
            layout='vertical'
            className='mb-2!'
            validateStatus={errors.address ? 'error' : ''}
            help={errors.address?.message}
          >
            <Controller
              name='address'
              control={control}
              render={({ field }) => (
                <Input
                  {...field}
                  placeholder='Số nhà, đường, phường/xã, quận/huyện...'
                  size='large'
                />
              )}
            />
          </Form.Item>

          <Form.Item
            label='Tỉnh / Thành phố'
            required
            layout='vertical'
            className='mb-2!'
            validateStatus={errors.provinceName ? 'error' : ''}
            help={errors.provinceName?.message}
          >
            <Controller
              name='provinceName'
              control={control}
              render={({ field }) => (
                <Input {...field} placeholder='Ví dụ: Hà Nội' size='large' />
              )}
            />
          </Form.Item>

          <Form.Item
            label='Mô tả rạp'
            required
            layout='vertical'
            className='mb-2!'
            validateStatus={errors.description ? 'error' : ''}
            help={errors.description?.message}
          >
            <Controller
              name='description'
              control={control}
              render={({ field }) => (
                <Input.TextArea
                  {...field}
                  placeholder='Nhập mô tả ngắn về rạp chiếu phim...'
                  size='large'
                  rows={3}
                  maxLength={500}
                  showCount
                />
              )}
            />
          </Form.Item>
        </div>

        {/* Cột phải: Bản đồ định vị và các input hidden */}
        <div className='flex flex-col gap-5'>
          <div className='flex flex-col gap-2 flex-1'>
            <label className='text-sm font-medium text-text'>
              Bản đồ định vị <span className='text-error-500'>*</span>
            </label>
            <div className='flex-1 min-h-75 md:min-h-100 overflow-hidden rounded-sm border border-border shadow-xs'>
              <MapboxMap
                latitude={viewState.latitude}
                longitude={viewState.longitude}
                zoom={viewState.zoom}
                onMove={(evt: ViewStateChangeEvent) =>
                  setViewState(evt.viewState)
                }
                onClick={handleMapClick}
                showSearch={true}
                onSearchSelect={handleSearchSelect}
              >
                {lat !== 0 && lng !== 0 && (
                  <Marker longitude={lng} latitude={lat} anchor='bottom'>
                    <div className='relative flex items-center justify-center'>
                      <div className='absolute h-8 w-8 animate-ping rounded-full bg-brand opacity-30'></div>
                      <div className='relative rounded-full border-2 border-white bg-brand p-1.5 shadow-lg'>
                        <MapPin size={16} fill='white' className='text-white' />
                      </div>
                    </div>
                    {/* Pin tail */}
                    <div className='mx-auto mt-0.5 h-0 w-0 border-l-[6px] border-r-[6px] border-t-8 border-l-transparent border-r-transparent border-t-brand'></div>
                  </Marker>
                )}
              </MapboxMap>
            </div>
            {errors.lat || errors.lng ? (
              <span className='text-sm text-error-500'>
                Vui lòng chọn vị trí rạp chiếu phim trên bản đồ.
              </span>
            ) : (
              <span className='text-xs text-text-subtle'>
                Di chuyển bản đồ và nhấp chọn vị trí chính xác của rạp.
              </span>
            )}
          </div>

          <input type='hidden' {...register('lat')} />
          <input type='hidden' {...register('lng')} />
        </div>
      </form>
    </div>
  )
}
