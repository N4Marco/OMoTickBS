import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Link } from 'react-router-dom'
import { Alert, Button, Form, Input } from 'antd'
import { ROUTES } from '@/constants/routes.constants'
import { loginSchema, type LoginFormValues } from '@/schemas/auth.schema'
import { useAuth } from './hooks/useAuth'

export function LoginForm() {
  const { serverError, handleLogin } = useAuth()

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

  return (
    <div className='flex min-h-screen items-center justify-center bg-white px-4'>
      <div className='w-full max-w-md rounded-sm border border-slate-200 bg-white p-8 shadow-lg'>
        <h1 className='mb-6 text-center text-2xl font-bold text-[#1D2D44]'>
          Đăng nhập
        </h1>

        {serverError && (
          <Alert className='mb-4' type='error' title={serverError} showIcon />
        )}
        <form
          onSubmit={handleSubmit((data) => handleLogin(data))}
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

        <p className='mt-4 text-center text-sm text-slate-500'>
          Chưa có tài khoản?{' '}
          <Link
            to={ROUTES.AUTH.REGISTER}
            className='font-semibold text-[#1D2D44] hover:underline'
          >
            Đăng ký ngay
          </Link>
        </p>
      </div>
    </div>
  )
}
