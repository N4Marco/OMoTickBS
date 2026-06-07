import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { loginSchema, type LoginFormValues } from '@/schemas/auth.schema'
import { useAuthStore } from '@/store/auth.store'
import { Button, Form, Input } from 'antd'
import { useAuth } from './hooks/useAuth'

export function LoginForm() {
  const { handleLogin } = useAuth()
  const setAuthMode = useAuthStore((s) => s.setAuthMode)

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
    <div className='w-full'>
      <h1 className='mb-6 text-center text-2xl font-semibold tracking-tight text-text'>
        Đăng nhập
      </h1>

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
          htmlType='submit'
          size='large'
          block
          loading={isSubmitting}
          className='rounded-sm! border border-border! bg-brand! hover:bg-brand-hover! hover:border-border-strong text-white!'
        >
          Đăng nhập
        </Button>
      </form>

      <p className='mt-4 text-center text-sm text-text-muted'>
        Chưa có tài khoản?{' '}
        <button
          type='button'
          onClick={() => setAuthMode('register')}
          className='font-semibold text-brand hover:underline cursor-pointer'
        >
          Đăng ký ngay
        </button>
      </p>
    </div>
  )
}
