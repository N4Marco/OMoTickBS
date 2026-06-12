import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { registerSchema, type RegisterFormValues } from '@/schemas/auth.schema'
import { useAuthStore } from '@/store/auth.store'
import { Button, Form, Input } from 'antd'
import { useAuth } from './hooks/useAuth'

export function RegisterForm() {
  const { isLoading, handleRegister } = useAuth()
  const setAuthMode = useAuthStore((s) => s.setAuthMode)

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
    <div className='w-full'>
      <h1 className='mb-6 text-center text-2xl font-semibold tracking-tight text-text'>
        Tạo tài khoản
      </h1>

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
          htmlType='submit'
          size='large'
          block
          loading={isLoading}
          className='rounded-sm! border border-border! bg-brand! hover:bg-brand-hover! hover:border-border-strong text-white!'
        >
          Đăng ký
        </Button>
      </form>

      <p className='mt-4 text-center text-sm text-text-muted'>
        Đã có tài khoản?{' '}
        <button
          type='button'
          onClick={() => setAuthMode('login')}
          className='font-semibold text-brand hover:underline cursor-pointer'
        >
          Đăng nhập
        </button>
      </p>
    </div>
  )
}
