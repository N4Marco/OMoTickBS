import { useState } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Button, Result, Spin } from 'antd'
import { Mail, Phone, Calendar, Edit3, X, Check } from 'lucide-react'
import { updateProfileSchema } from '@/schemas/user.schema'
import type { UpdateProfileFormValues } from '@/schemas/user.schema'
import { useUserProfile } from './hooks/useUserProfile'
import { formatDate } from '@/utils/date.utils'
import { Avatar } from '@/components/ui/Avatar'
import { useFilePreview } from '@/hooks/use-file-preview'

export default function ProfileContainer() {
  const {
    previewUrl: previewAvatar,
    createPreview,
    clearPreview
  } = useFilePreview()

  const {
    profile,
    isLoading,
    refetch,
    handleUpdateProfile,
    isUpdatingProfile
  } = useUserProfile()

  const {
    register,
    handleSubmit,
    reset,
    setValue,
    control,
    formState: { errors, isDirty, dirtyFields }
  } = useForm<UpdateProfileFormValues>({
    resolver: zodResolver(updateProfileSchema),
    values: {
      fullName: profile?.fullName ?? '',
      phone: profile?.phone ?? '',
      avatar: profile?.avatarUrl ?? '',
      removeAvatar: false
    }
  })

  const removeAvatarValue = useWatch({
    control,
    name: 'removeAvatar'
  })
  const displayAvatar = removeAvatarValue
    ? null
    : previewAvatar || profile?.avatarUrl

  const [isEditing, setIsEditing] = useState(false)

  const handleCancelEdit = () => {
    reset()
    clearPreview()
    setIsEditing(false)
  }

  const handleAvatarChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0]
    if (file) {
      setValue('avatar', file, { shouldDirty: true })
      setValue('removeAvatar', false, { shouldDirty: true })
      createPreview(file)
      setIsEditing(true)
    }
    e.target.value = ''
  }

  // Hàm xóa avatar
  const handleRemoveAvatar = () => {
    setValue('avatar', '', { shouldDirty: true })
    if (profile?.avatarUrl) {
      setValue('removeAvatar', true, { shouldDirty: true })
    } else {
      setValue('removeAvatar', false, { shouldDirty: true })
    }
    clearPreview()
    setIsEditing(true)
  }

  // Hàm submit form
  const onSubmit = async (values: UpdateProfileFormValues) => {
    handleUpdateProfile(values, dirtyFields)
    clearPreview()
    setIsEditing(false)
  }

  // Skeleton
  if (isLoading) {
    return (
      <div className='flex min-h-[60vh] items-center justify-center'>
        <Spin size='large' description='Đang tải hồ sơ...' />
      </div>
    )
  }

  // Fail return
  if (!profile) {
    return (
      <div className='w-full'>
        <Result
          status='500'
          title='Lỗi tải hồ sơ'
          subTitle='Đã có lỗi xảy ra khi tải hồ sơ của bạn.'
          extra={
            <Button type='primary' onClick={() => refetch()}>
              Thử lại
            </Button>
          }
        />
      </div>
    )
  }

  const renderInfoRow = (
    icon: React.ReactNode,
    label: string,
    value: string | null | undefined
  ) => (
    <div className='flex items-start gap-4 rounded-sm border border-border  px-4 py-3'>
      <div className='mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-sm  text-brand'>
        {icon}
      </div>
      <div className='min-w-0 flex-1'>
        <p className='text-[11px] font-bold uppercase tracking-wider text-text-subtle'>
          {label}
        </p>
        <p className='mt-0.5 truncate text-sm font-medium text-text'>
          {value || (
            <span className='text-text-subtle italic'>Chưa cập nhật</span>
          )}
        </p>
      </div>
    </div>
  )

  return (
    <div className='min-h-[calc(100vh-64px)] bg-bg px-4 py-10 sm:px-6 lg:px-8'>
      <div className='mx-auto max-w-2xl space-y-8'>
        {/* Main card */}
        <div className='overflow-hidden rounded-sm bg-surface border border-border shadow-sm'>
          {/* Avatar & identity banner */}
          <div className='flex flex-col items-center space-y-4 bg-transparent px-6 pb-8 pt-10'>
            <Avatar
              src={displayAvatar}
              userName={profile.fullName}
              size={112}
              className='border-border shadow-md z-0'
              isLoading={isUpdatingProfile}
              onAvatarChange={handleAvatarChange}
              onRemoveAvatar={handleRemoveAvatar}
            />
            <div className='font-display text-lg'>{profile.fullName}</div>
          </div>

          <div className='border-t border-border' />

          {/* Info / Edit section */}
          <div className='p-6 sm:p-8'>
            <div className='mb-5 flex items-center justify-between'>
              <h3 className='font-bold text-brand font-display'>
                Thông tin cá nhân
              </h3>
              {!isEditing && (
                <Button
                  size='small'
                  onClick={() => setIsEditing(true)}
                  className='flex items-center gap-1.5 rounded-sm border-border text-text-muted hover:border-brand hover:text-brand cursor-pointer'
                  icon={<Edit3 className='h-3.5 w-3.5' />}
                >
                  Chỉnh sửa
                </Button>
              )}
            </div>

            {isEditing ? (
              // Edit mode
              <form onSubmit={handleSubmit(onSubmit)} className='space-y-5'>
                {/* Full name field */}
                <div className='space-y-1.5'>
                  <label
                    htmlFor='profile-fullName'
                    className='block text-xs font-bold uppercase tracking-wider text-text-subtle'
                  >
                    Họ và tên <span className='text-error-500'>*</span>
                  </label>
                  <input
                    id='profile-fullName'
                    {...register('fullName')}
                    placeholder='Nguyễn Văn A'
                    className='w-full rounded-sm border border-border bg-bg px-3.5 py-2.5 text-sm text-text outline-none transition-all placeholder:text-text-subtle/50 focus:border-brand focus:ring-2 focus:ring-brand-subtle'
                  />
                  {errors.fullName && (
                    <p className='text-xs text-error-500'>
                      {errors.fullName.message}
                    </p>
                  )}
                </div>

                {/* Phone field */}
                <div className='space-y-1.5'>
                  <label
                    htmlFor='profile-phone'
                    className='block text-xs font-bold uppercase tracking-wider text-text-subtle'
                  >
                    Số điện thoại
                  </label>
                  <input
                    id='profile-phone'
                    {...register('phone')}
                    placeholder='0901234567'
                    className='w-full rounded-sm border border-border bg-bg px-3.5 py-2.5 text-sm text-text outline-none transition-all placeholder:text-text-subtle/50 focus:border-brand focus:ring-2 focus:ring-brand-subtle'
                  />
                  {errors.phone && (
                    <p className='text-xs text-error-500'>
                      {errors.phone.message}
                    </p>
                  )}
                </div>

                {/* Email (read-only) */}
                <div className='space-y-1.5'>
                  <label className='block text-xs font-bold uppercase tracking-wider text-text-subtle'>
                    Email
                  </label>
                  <div className='flex items-center gap-2 rounded-sm border border-border bg-bg px-3.5 py-2.5 text-sm text-text-subtle'>
                    <Mail className='h-4 w-4 shrink-0' />
                    <span>{profile.email}</span>
                    <span className='ml-auto rounded-full  px-2 py-0.5 text-[10px] font-semibold text-text-subtle border border-border'>
                      Không thể thay đổi
                    </span>
                  </div>
                </div>

                {/* Action buttons */}
                <div className='flex gap-3 pt-2'>
                  <Button
                    type='primary'
                    htmlType='submit'
                    loading={isUpdatingProfile}
                    disabled={!isDirty}
                    className='flex-1 rounded-sm cursor-pointer'
                    icon={<Check className='h-4 w-4' />}
                  >
                    Lưu thay đổi
                  </Button>
                  <Button
                    onClick={handleCancelEdit}
                    disabled={isUpdatingProfile}
                    className='rounded-sm border-border  text-text hover:/80 cursor-pointer'
                    icon={<X className='h-4 w-4' />}
                  >
                    Hủy
                  </Button>
                </div>
              </form>
            ) : (
              // View mode
              <div className='space-y-3'>
                {renderInfoRow(
                  <Mail className='h-4 w-4' />,
                  'Email',
                  profile.email
                )}
                {renderInfoRow(
                  <Phone className='h-4 w-4' />,
                  'Số điện thoại',
                  profile.phone
                )}
                {renderInfoRow(
                  <Calendar className='h-4 w-4' />,
                  'Ngày tham gia',
                  formatDate(profile.createdAt)
                )}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  )
}
