import { z } from 'zod'

const MAX_FILE_SIZE = 5 * 1024 * 1024
const ACCEPTED_IMAGE_TYPES = [
  'image/jpeg',
  'image/jpg',
  'image/png',
  'image/webp'
]

// Schema update profile ở cả public và manager layout
export const updateProfileSchema = z.object({
  fullName: z
    .string()
    .min(1, 'Họ và tên không được để trống')
    .max(100, 'Họ và tên không được vượt quá 100 ký tự')
    .optional(),
  phone: z
    .string()
    .trim()
    .refine((val) => val === '' || /^[0-9]{10,15}$/.test(val), {
      message: 'Số điện thoại không hợp lệ (yêu cầu từ 10 đến 15 chữ số)'
    })
    .optional(),
  avatar: z
    .any()
    .refine(
      (file) =>
        !file || typeof file === 'string' || file?.size <= MAX_FILE_SIZE,
      'Kích thước ảnh tối đa là 5MB.'
    )
    .refine(
      (file) =>
        !file ||
        typeof file === 'string' ||
        ACCEPTED_IMAGE_TYPES.includes(file?.type),
      'Chỉ chấp nhận các định dạng .jpg, .jpeg, .png và .webp.'
    )
    .optional(),
  removeAvatar: z.boolean().optional()
})

export type UpdateProfileFormValues = z.infer<typeof updateProfileSchema>
