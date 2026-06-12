import { z } from 'zod'
export const ACCEPTED_IMAGE_TYPES = ['image/jpeg', 'image/png', 'image/webp']
export const ACCEPTED_DOC_TYPES = [...ACCEPTED_IMAGE_TYPES, 'application/pdf']
export const MAX_FILE_SIZE_MB = 5

export const documentUploadItemSchema = (
  _maxFiles: number,
  required = true
) => {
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

/** Schema cho thông tin cơ bản Cinema không bao gồm logo — dùng cho cinema chi nhánh. */
export const cinemaCoreInfoSchema = z.object({
  name: z
    .string()
    .min(2, 'Tên rạp phải có ít nhất 2 ký tự.')
    .max(100, 'Tên rạp tối đa 100 ký tự.'),
  address: z.string().min(5, 'Địa chỉ phải có ít nhất 5 ký tự.'),
  provinceName: z.string().min(2, 'Vui lòng nhập tên tỉnh/thành phố.'),
  lat: z.number(),
  lng: z.number(),
  hotline: z
    .string()
    .trim()
    .min(1, 'Vui lòng nhập hotline rạp chiếu.')
    .regex(
      /^[0-9]{10,15}$/,
      'Hotline không hợp lệ (yêu cầu từ 10 đến 15 chữ số)'
    ),
  description: z
    .string()
    .min(1, 'Vui lòng nhập mô tả rạp chiếu.')
    .max(500, 'Mô tả tối đa 500 ký tự.')
})

/** Schema đầy đủ bao gồm logo — dùng cho primary cinema khi onboarding thương hiệu. */
export const cinemaBasicInfoSchema = cinemaCoreInfoSchema.extend({
  sameAsBrand: z.boolean(),
  logoFile: z.instanceof(File).nullable(),
  removeLogo: z.boolean().optional()
})

export const cinemaDocumentsSchema = z.object({
  branchBusinessCertificate: documentUploadItemSchema(1, true),
  fireSafetyCertificate: documentUploadItemSchema(1, true),
  foodSafetyLicense: documentUploadItemSchema(1, false),
  premisesLeaseContract: documentUploadItemSchema(1, false),
  cinemaLocationLicense: documentUploadItemSchema(1, false)
})
