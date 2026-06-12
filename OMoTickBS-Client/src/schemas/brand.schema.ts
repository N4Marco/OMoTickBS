import { z } from 'zod'
export const ACCEPTED_IMAGE_TYPES = ['image/jpeg', 'image/png', 'image/webp']
export const ACCEPTED_DOC_TYPES = [...ACCEPTED_IMAGE_TYPES, 'application/pdf']
export const MAX_FILE_SIZE_MB = 5

export const documentUploadItemSchema = (required = true) => {
  return z
    .object({
      files: z.array(z.instanceof(File)),
      existingFiles: z.array(z.any()),
      deletedFileIds: z.array(z.string()),
      note: z.string().max(2000, 'Ghi chú tối đa 2000 ký tự.'),
      documentNumber: z.string().optional(),
      legalRepresentativeName: z.string().optional(),
      issueDate: z.string().optional(),
      expiryDate: z.string().optional()
    })
    .superRefine((val, ctx) => {
      const activeCount =
        val.existingFiles.filter((f) => !val.deletedFileIds.includes(f.id))
          .length + val.files.length

      if (required && activeCount === 0) {
        ctx.addIssue({
          code: 'custom',
          message: 'Vui lòng chọn ít nhất 1 tài liệu.',
          path: ['files']
        })
      }

      for (let i = 0; i < val.files.length; i++) {
        const file = val.files[i]
        if (!ACCEPTED_DOC_TYPES.includes(file.type)) {
          ctx.addIssue({
            code: 'custom',
            message: 'Chỉ chấp nhận file ảnh (JPEG, PNG, WebP) hoặc PDF.',
            path: ['files', i]
          })
        }
        if (file.size > MAX_FILE_SIZE_MB * 1024 * 1024) {
          ctx.addIssue({
            code: 'custom',
            message: `File không được vượt quá ${MAX_FILE_SIZE_MB}MB.`,
            path: ['files', i]
          })
        }
      }
    })
}

export const brandBasicInfoSchema = z.object({
  name: z
    .string()
    .min(1, 'Tên thương hiệu không được để trống.')
    .max(100, 'Tên thương hiệu tối đa 100 ký tự.'),
  description: z.string().max(2000, 'Mô tả tối đa 2000 ký tự.').optional(),
  hotline: z
    .string()
    .max(20, 'Hotline tối đa 20 ký tự.')
    .regex(/^[0-9+\-\s()]*$/, 'Hotline không hợp lệ.')
    .optional(),
  logo: z
    .instanceof(File)
    .refine(
      (f) => ACCEPTED_IMAGE_TYPES.includes(f.type),
      'Chỉ chấp nhận file ảnh (JPEG, PNG, WebP).'
    )
    .refine(
      (f) => f.size <= MAX_FILE_SIZE_MB * 1024 * 1024,
      `File không được vượt quá ${MAX_FILE_SIZE_MB}MB.`
    )
    .nullable()
    .optional(),
  removeLogo: z.boolean().nullable().optional()
})

export const brandDocumentsSchema = z.object({
  businessLicense: documentUploadItemSchema(true),
  filmLicense: documentUploadItemSchema(true),
  trademarkCertificate: documentUploadItemSchema(true)
})
