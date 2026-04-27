import { useState } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { Alert, Button, Form, Input } from 'antd'
import { login } from '@/api/auth.api'
import { ROUTES } from '@/constants/routes.constants'
import type { ApiError } from '@/lib/axios'
import { loginSchema, type LoginFormValues } from '@/schemas/auth.schema'
import { useAuthStore, selectIsAuthenticated } from '@/store'
import type { UserRole } from '@/types/auth.types'

export function LoginForm() {
  const isAuthenticated = useAuthStore(selectIsAuthenticated)
  const setAuth = useAuthStore((s) => s.setAuth)
  const navigate = useNavigate()
  const location = useLocation()
  const from =
    (location.state as { from?: Location })?.from?.pathname ?? ROUTES.HOME

  const [serverError, setServerError] = useState<string | null>(null)

  const {
    control,
    handleSubmit,
    formState: { errors, isSubmitting }
  } = useForm<LoginFormValues>({
    resolver: zodResolver(loginSchema),
    defaultValues: {
      email: '',
      password: ''
    }
  })

  if (isAuthenticated) {
    return <Navigate to={from} replace />
  }

  const onSubmit = async (values: LoginFormValues) => {
    setServerError(null)

    try {
      const { accessToken, user } = await login(values)
      setAuth({ accessToken }, user)
      navigate(resolveRedirect(user.role, from), { replace: true })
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
                  placeholder='Mật khẩu'
                  size='large'
                  autoComplete='current-password'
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

const DASHBOARD_ROLES: UserRole[] = [
  'TICKET_STAFF',
  'CINEMA_MANAGER',
  'BRAND_ADMIN',
  'SUPER_ADMIN'
]

function resolveRedirect(role: UserRole, from: string): string {
  const isDefaultFrom = from === ROUTES.HOME || from === ROUTES.AUTH.LOGIN

  if (isDefaultFrom && role === 'TICKET_STAFF') {
    return ROUTES.MANAGE.POS
  }

  if (isDefaultFrom && DASHBOARD_ROLES.includes(role)) {
    return ROUTES.MANAGE.ROOT
  }

  return from
}
