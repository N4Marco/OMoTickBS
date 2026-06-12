import { useState } from 'react'
import { Controller, useForm, useWatch } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Form, Input } from 'antd'
import {
  Marker,
  type MapMouseEvent,
  type ViewStateChangeEvent
} from 'react-map-gl/mapbox'
import { MapPin } from 'lucide-react'
import { MapboxMap } from '@/components/layout/MapboxMap'
import type { CinemaBasicInfoCoreValues } from '@/types/cinema/cinema.form'
import { cinemaCoreInfoSchema } from '@/schemas/cinema.schema'
import { DEFAULT_LOCATION } from '@/constants/locations.constants'

interface Step1CinemaInfoFormProps {
  cinemaId: string | null
  defaultValues: CinemaBasicInfoCoreValues
  onNext: (values: CinemaBasicInfoCoreValues) => Promise<void>
  onDirectNext?: () => void
}

export default function Step1CinemaInfoForm({
  cinemaId,
  defaultValues,
  onNext,
  onDirectNext
}: Step1CinemaInfoFormProps) {
  const {
    control,
    handleSubmit,
    setValue,
    register,
    formState: { errors, isDirty }
  } = useForm<CinemaBasicInfoCoreValues>({
    resolver: zodResolver(cinemaCoreInfoSchema),
    mode: 'onChange',
    values: defaultValues
  })

  const lat = useWatch({ control, name: 'lat' })
  const lng = useWatch({ control, name: 'lng' })

  const [viewState, setViewState] = useState({
    latitude: lat === 0 ? DEFAULT_LOCATION.lat : lat,
    longitude: lng === 0 ? DEFAULT_LOCATION.lng : lng,
    zoom: 15
  })

  const handleMapClick = (evt: MapMouseEvent) => {
    const { lat: clickLat, lng: clickLng } = evt.lngLat
    setValue('lat', clickLat, { shouldValidate: true, shouldDirty: true })
    setValue('lng', clickLng, { shouldValidate: true, shouldDirty: true })
  }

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

  const onSubmit = (data: CinemaBasicInfoCoreValues) => {
    if (!isDirty && cinemaId) {
      onDirectNext?.()
    } else {
      onNext(data)
    }
  }

  return (
    <div className='w-full'>
      <form
        id='cinema-basic-info-form'
        onSubmit={handleSubmit(onSubmit)}
        noValidate
        className='grid grid-cols-1 md:grid-cols-2 gap-8'
      >
        <div className='flex flex-col'>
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
                  rows={4}
                  maxLength={500}
                  showCount
                />
              )}
            />
          </Form.Item>
        </div>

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
