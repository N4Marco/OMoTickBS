import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { useState } from 'react'
import { Alert, Button, Form, Input } from 'antd'
import { login } from '@/api/auth.api'
import { loginSchema, type LoginFormValues } from '@/schemas/auth.schema'
import { useAuthStore, selectIsAuthenticated } from '@/store'
import { ROUTES } from '@/constants/routes.constants'
import type { ApiError } from '@/lib/axios'

export default function LoginPage() {
  const isAuthenticated = useAuthStore(selectIsAuthenticated)
  const setAuth = useAuthStore((s) => s.setAuth)
  const navigate = useNavigate()
  const location = useLocation()
  const from =
    (location.state as { from?: Location })?.from?.pathname ?? ROUTES.HOME

  const [serverError, setServerError] = useState<string | null>(null)

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting }
  } = useForm<LoginFormValues>({
    resolver: zodResolver(loginSchema)
  })

  if (isAuthenticated) {
    return <Navigate to={from} replace />
  }

  const onSubmit = async (values: LoginFormValues) => {
    setServerError(null)
    try {
      const { accessToken, user } = await login(values)
      setAuth({ accessToken }, user)
      navigate(from, { replace: true })
    } catch (err) {
      const apiErr = err as ApiError
      setServerError(apiErr.userMessage ?? 'Đăng nhập thất bại.')
    }
  }

  return (
    <div className='flex min-h-screen items-center justify-center bg-gray-50 px-4'>
      <div className='w-full max-w-md rounded-2xl bg-white p-8 shadow-lg'>
        <h1 className='mb-6 text-center text-2xl font-bold text-gray-900'>
          Đăng nhập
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
            validateStatus={errors.password ? 'error' : ''}
            help={errors.password?.message}
          >
            <Input.Password
              {...register('password')}
              placeholder='Mật khẩu'
              size='large'
              autoComplete='current-password'
            />
          </Form.Item>

          <Button
            type='primary'
            htmlType='submit'
            size='large'
            block
            loading={isSubmitting}
          >
            Đăng nhập
          </Button>
        </form>

        <p className='mt-4 text-center text-sm text-gray-500'>
          Chưa có tài khoản?{' '}
          <Link
            to={ROUTES.AUTH.REGISTER}
            className='text-blue-600 hover:underline'
          >
            Đăng ký ngay
          </Link>
        </p>
      </div>
    </div>
  )
}
