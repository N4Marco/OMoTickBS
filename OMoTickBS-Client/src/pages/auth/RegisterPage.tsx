import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Link, useNavigate } from 'react-router-dom'
import { useState } from 'react'
import { Alert, Button, Form, Input, message } from 'antd'
import { register as registerUser } from '@/api/auth.api'
import { registerSchema, type RegisterFormValues } from '@/schemas/auth.schema'
import { ROUTES } from '@/constants/routes.constants'
import type { ApiError } from '@/lib/axios'

export default function RegisterPage() {
  const navigate = useNavigate()
  const [serverError, setServerError] = useState<string | null>(null)
  const [messageApi, contextHolder] = message.useMessage()

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting }
  } = useForm<RegisterFormValues>({
    resolver: zodResolver(registerSchema)
  })

  const onSubmit = async (values: RegisterFormValues) => {
    setServerError(null)
    try {
      await registerUser({
        fullName: values.fullName,
        email: values.email,
        password: values.password,
        phoneNumber: values.phoneNumber || undefined
      })
      await messageApi.success('Đăng ký thành công! Vui lòng đăng nhập.', 2)
      navigate(ROUTES.AUTH.LOGIN, { replace: true })
    } catch (err) {
      const apiErr = err as ApiError
      setServerError(apiErr.userMessage ?? 'Đăng ký thất bại.')
    }
  }

  return (
    <div className='flex min-h-screen items-center justify-center bg-gray-50 px-4'>
      {contextHolder}
      <div className='w-full max-w-md rounded-2xl bg-white p-8 shadow-lg'>
        <h1 className='mb-6 text-center text-2xl font-bold text-gray-900'>
          Tạo tài khoản
        </h1>

        {serverError && (
          <Alert className='mb-4' type='error' message={serverError} showIcon />
        )}

        <form
          onSubmit={handleSubmit(onSubmit)}
          noValidate
          className='space-y-4'
        >
          <Form.Item
            validateStatus={errors.fullName ? 'error' : ''}
            help={errors.fullName?.message}
          >
            <Input
              {...register('fullName')}
              placeholder='Họ và tên'
              size='large'
              autoComplete='name'
            />
          </Form.Item>

          <Form.Item
            validateStatus={errors.email ? 'error' : ''}
            help={errors.email?.message}
          >
            <Input
              {...register('email')}
              type='email'
              placeholder='Email'
              size='large'
              autoComplete='email'
            />
          </Form.Item>

          <Form.Item
            validateStatus={errors.phoneNumber ? 'error' : ''}
            help={errors.phoneNumber?.message}
          >
            <Input
              {...register('phoneNumber')}
              type='tel'
              placeholder='Số điện thoại (tuỳ chọn)'
              size='large'
              autoComplete='tel'
            />
          </Form.Item>

          <Form.Item
            validateStatus={errors.password ? 'error' : ''}
            help={errors.password?.message}
          >
            <Input.Password
              {...register('password')}
              placeholder='Mật khẩu (tối thiểu 8 ký tự)'
              size='large'
              autoComplete='new-password'
            />
          </Form.Item>

          <Form.Item
            validateStatus={errors.confirmPassword ? 'error' : ''}
            help={errors.confirmPassword?.message}
          >
            <Input.Password
              {...register('confirmPassword')}
              placeholder='Xác nhận mật khẩu'
              size='large'
              autoComplete='new-password'
            />
          </Form.Item>

          <Button
            type='primary'
            htmlType='submit'
            size='large'
            block
            loading={isSubmitting}
          >
            Đăng ký
          </Button>
        </form>

        <p className='mt-4 text-center text-sm text-gray-500'>
          Đã có tài khoản?{' '}
          <Link
            to={ROUTES.AUTH.LOGIN}
            className='text-blue-600 hover:underline'
          >
            Đăng nhập
          </Link>
        </p>
      </div>
    </div>
  )
}
