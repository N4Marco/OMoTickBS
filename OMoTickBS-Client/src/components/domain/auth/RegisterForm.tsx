import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Link } from 'react-router-dom'
import { Alert, Button, Form, Input } from 'antd'
import { ROUTES } from '@/constants/routes.constants'
import { registerSchema, type RegisterFormValues } from '@/schemas/auth.schema'

import { useAuth } from './hooks/useAuth'

export function RegisterForm() {
  const { isLoading, serverError, handleRegister } = useAuth()

  const {
    control,
    handleSubmit,
    formState: { errors }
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

  return (
    <div className='flex min-h-screen items-center justify-center bg-white px-4'>
      <div className='w-full max-w-md rounded-sm border border-slate-200 bg-white p-8 shadow-lg'>
        <h1 className='mb-6 text-center text-2xl font-bold text-[#1D2D44]'>
          Tạo tài khoản
        </h1>

        {serverError && (
          <Alert className='mb-4' type='error' title={serverError} showIcon />
        )}
        <form
          onSubmit={handleSubmit((data) => handleRegister(data))}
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
            loading={isLoading}
          >
            Đăng ký
          </Button>
        </form>

        <p className='mt-4 text-center text-sm text-slate-500'>
          Đã có tài khoản?{' '}
          <Link
            to={ROUTES.AUTH.LOGIN}
            className='font-semibold text-[#1D2D44] hover:underline'
          >
            Đăng nhập
          </Link>
        </p>
      </div>
    </div>
  )
}
