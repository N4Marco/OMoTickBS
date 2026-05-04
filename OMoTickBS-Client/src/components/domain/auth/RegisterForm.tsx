import { useState } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { Alert, Button, Form, Input } from 'antd'
import { login, register as registerUser } from '@/api/auth.api'
import { ROUTES } from '@/constants/routes.constants'
import type { ApiError } from '@/lib/axios'
import { registerSchema, type RegisterFormValues } from '@/schemas/auth.schema'
import { selectIsAuthenticated, useAuthStore } from '@/store'

export function RegisterForm() {
  const navigate = useNavigate()
  const isAuthenticated = useAuthStore(selectIsAuthenticated)
  const setAuth = useAuthStore((s) => s.setAuth)
  const [serverError, setServerError] = useState<string | null>(null)

  const {
    control,
    handleSubmit,
    formState: { errors, isSubmitting }
  } = useForm<RegisterFormValues>({
    resolver: zodResolver(registerSchema),
    defaultValues: {
      fullName: '',
      email: '',
      phoneNumber: '',
      password: '',
      confirmPassword: ''
    }
  })

  if (isAuthenticated) {
    return <Navigate to={ROUTES.HOME} replace />
  }

  const onSubmit = async (values: RegisterFormValues) => {
    try {
      await registerUser({
        fullName: values.fullName,
        email: values.email,
        password: values.password,
        phoneNumber: values.phoneNumber || undefined
      })
      const { accessToken, user } = await login({
        email: values.email,
        password: values.password
      })
      setAuth({ accessToken }, user)
      navigate(ROUTES.HOME, { replace: true })
    } catch (err) {
      const apiErr = err as ApiError
      setServerError(apiErr.userMessage ?? 'Đăng ký thất bại.')
    }
  }

  return (
    <div className='flex min-h-screen items-center justify-center px-4'>
      <div className='w-full max-w-md rounded-2xl p-8 shadow-lg'>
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
            <Controller
              name='fullName'
              control={control}
              render={({ field }) => (
                <Input
                  {...field}
                  value={field.value ?? ''}
                  placeholder='Họ và tên'
                  size='large'
                  autoComplete='name'
                />
              )}
            />
          </Form.Item>

          <Form.Item
            validateStatus={errors.email ? 'error' : ''}
            help={errors.email?.message}
          >
            <Controller
              name='email'
              control={control}
              render={({ field }) => (
                <Input
                  {...field}
                  value={field.value ?? ''}
                  type='email'
                  placeholder='Email'
                  size='large'
                  autoComplete='email'
                />
              )}
            />
          </Form.Item>

          <Form.Item
            validateStatus={errors.phoneNumber ? 'error' : ''}
            help={errors.phoneNumber?.message}
          >
            <Controller
              name='phoneNumber'
              control={control}
              render={({ field }) => (
                <Input
                  {...field}
                  value={field.value ?? ''}
                  type='tel'
                  placeholder='Số điện thoại (tùy chọn)'
                  size='large'
                  autoComplete='tel'
                />
              )}
            />
          </Form.Item>

          <Form.Item
            validateStatus={errors.password ? 'error' : ''}
            help={errors.password?.message}
          >
            <Controller
              name='password'
              control={control}
              render={({ field }) => (
                <Input.Password
                  {...field}
                  value={field.value ?? ''}
                  placeholder='Mật khẩu (tối thiểu 8 ký tự)'
                  size='large'
                  autoComplete='new-password'
                />
              )}
            />
          </Form.Item>

          <Form.Item
            validateStatus={errors.confirmPassword ? 'error' : ''}
            help={errors.confirmPassword?.message}
          >
            <Controller
              name='confirmPassword'
              control={control}
              render={({ field }) => (
                <Input.Password
                  {...field}
                  value={field.value ?? ''}
                  placeholder='Xác nhận mật khẩu'
                  size='large'
                  autoComplete='new-password'
                />
              )}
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
