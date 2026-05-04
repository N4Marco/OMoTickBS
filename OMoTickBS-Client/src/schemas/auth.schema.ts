import { z } from 'zod'

export const loginSchema = z.object({
  email: z
    .string()
    .min(1, 'Email không được để trống.')
    .email('Email không hợp lệ.'),
  password: z.string().min(8, 'Mật khẩu phải từ 8 ký tự trở lên.')
})

export const registerSchema = z
  .object({
    fullName: z
      .string()
      .min(1, 'Họ tên không được để trống.')
      .max(100, 'Họ tên tối đa 100 ký tự.'),
    email: z
      .string()
      .min(1, 'Email không được để trống.')
      .email('Email không hợp lệ.')
      .max(255, 'Email tối đa 255 ký tự.'),
    phoneNumber: z
      .string()
      .regex(/^(\d{10,11})?$/, 'Số điện thoại phải có 10–11 chữ số.')
      .optional()
      .or(z.literal('')),
    password: z
      .string()
      .min(8, 'Mật khẩu phải từ 8 ký tự trở lên.')
      .max(128, 'Mật khẩu tối đa 128 ký tự.'),
    confirmPassword: z.string().min(1, 'Vui lòng xác nhận mật khẩu.')
  })
  .refine((data) => data.password === data.confirmPassword, {
    message: 'Mật khẩu xác nhận không khớp.',
    path: ['confirmPassword']
  })

export type LoginFormValues = z.infer<typeof loginSchema>
export type RegisterFormValues = z.infer<typeof registerSchema>
