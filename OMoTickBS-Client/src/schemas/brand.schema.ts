import { z } from 'zod'

// ─── Brand basic info (onboarding step 1) ────────────────────────────────

export const brandBasicInfoSchema = z.object({
  name: z
    .string()
    .min(1, 'Tên thương hiệu không được để trống.')
    .max(100, 'Tên thương hiệu tối đa 100 ký tự.'),
  description: z.string().max(2000, 'Mô tả tối đa 2000 ký tự.').optional()
})

// ─── File validation helper ───────────────────────────────────────────────

const ACCEPTED_IMAGE_TYPES = ['image/jpeg', 'image/png', 'image/webp']
const ACCEPTED_DOC_TYPES = [...ACCEPTED_IMAGE_TYPES, 'application/pdf']
const MAX_FILE_SIZE_MB = 10

export function validateLogoFile(file: File): string | null {
  if (!ACCEPTED_IMAGE_TYPES.includes(file.type)) {
    return 'Chỉ chấp nhận file ảnh (JPEG, PNG, WebP).'
  }
  if (file.size > MAX_FILE_SIZE_MB * 1024 * 1024) {
    return `File không được vượt quá ${MAX_FILE_SIZE_MB}MB.`
  }
  return null
}

export function validateDocumentFile(file: File): string | null {
  if (!ACCEPTED_DOC_TYPES.includes(file.type)) {
    return 'Chỉ chấp nhận file ảnh (JPEG, PNG, WebP) hoặc PDF.'
  }
  if (file.size > MAX_FILE_SIZE_MB * 1024 * 1024) {
    return `File không được vượt quá ${MAX_FILE_SIZE_MB}MB.`
  }
  return null
}
