import { useEffect, useRef, useState } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Alert, Button, Form, Input } from 'antd'
import { z } from 'zod'
import { getErrorMessage, type ErrorCode } from '@/constants/error-codes.constants'
import type { ApiError } from '@/lib/axios'
import type { CinemaBasicInfoValues } from '@/types/cinema.types'

const cinemaBasicInfoSchema = z.object({
  name: z.string().min(2, 'Tên rạp phải có ít nhất 2 ký tự.').max(100, 'Tên rạp tối đa 100 ký tự.'),
  address: z.string().min(5, 'Địa chỉ phải có ít nhất 5 ký tự.'),
  provinceName: z.string().min(2, 'Vui lòng nhập tên tỉnh/thành phố.'),
  lat: z.number(),
  longitude: z.number()
})

interface Props {
  cinemaId: string | null
  defaultValues: CinemaBasicInfoValues
  onNext: (values: CinemaBasicInfoValues) => Promise<void>
}

export default function CinemaStepBasicInfo({ cinemaId, defaultValues, onNext }: Props) {
  const [serverError, setServerError] = useState<string | null>(null)

  const {
    control,
    handleSubmit,
    formState: { errors, isSubmitting }
  } = useForm<CinemaBasicInfoValues>({
    resolver: zodResolver(cinemaBasicInfoSchema),
    values: defaultValues
  })

  const onSubmit = async (values: CinemaBasicInfoValues) => {
    setServerError(null)
    try {
      await onNext(values)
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
          Thông tin rạp chiếu phim
        </h2>
        <p className='text-sm text-gray-500'>
          {cinemaId ? 'Cập nhật thông tin rạp chính của thương hiệu.' : 'Nhập thông tin cho rạp chiếu phim chính.'}
        </p>
      </div>

      {serverError && (
        <Alert className='mb-4' type='error' message={serverError} showIcon />
      )}

      <form
        onSubmit={handleSubmit(onSubmit)}
        noValidate
        className='flex flex-col gap-5'
      >
        <Form.Item
          label='Tên rạp'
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
                placeholder='Ví dụ: CGV Vincom Bà Triệu'
                size='large'
                maxLength={100}
                showCount
              />
            )}
          />
        </Form.Item>

        <Form.Item
          label='Địa chỉ'
          required
          layout='vertical'
          className='mb-0'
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
          className='mb-0'
          validateStatus={errors.provinceName ? 'error' : ''}
          help={errors.provinceName?.message}
        >
          <Controller
            name='provinceName'
            control={control}
            render={({ field }) => (
              <Input
                {...field}
                placeholder='Ví dụ: Hà Nội'
                size='large'
              />
            )}
          />
        </Form.Item>

        <div className='grid grid-cols-2 gap-4'>
          <Form.Item
            label='Vĩ độ (Latitude)'
            required
            layout='vertical'
            className='mb-0'
            validateStatus={errors.lat ? 'error' : ''}
            help={errors.lat?.message}
          >
            <Controller
              name='lat'
              control={control}
              render={({ field }) => (
                <Input
                  {...field}
                  value={field.value === 0 ? '' : field.value}
                  onChange={(e) => field.onChange(parseFloat(e.target.value) || 0)}
                  placeholder='21.028511'
                  size='large'
                  type='number'
                  step='any'
                />
              )}
            />
          </Form.Item>

          <Form.Item
            label='Kinh độ (Longitude)'
            required
            layout='vertical'
            className='mb-0'
            validateStatus={errors.longitude ? 'error' : ''}
            help={errors.longitude?.message}
          >
            <Controller
              name='longitude'
              control={control}
              render={({ field }) => (
                <Input
                  {...field}
                  value={field.value === 0 ? '' : field.value}
                  onChange={(e) => field.onChange(parseFloat(e.target.value) || 0)}
                  placeholder='105.804817'
                  size='large'
                  type='number'
                  step='any'
                />
              )}
            />
          </Form.Item>
        </div>

        <div className='flex justify-end pt-4'>
          <Button
            type='primary'
            htmlType='submit'
            size='large'
            loading={isSubmitting}
          >
            Tiếp theo
          </Button>
        </div>
      </form>
    </div>
  )
}
