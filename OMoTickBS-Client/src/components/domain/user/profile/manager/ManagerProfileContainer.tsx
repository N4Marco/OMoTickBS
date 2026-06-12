import { useState } from 'react'
import { Card, Skeleton, Tag, Typography, Result, Button } from 'antd'
import {
  Mail,
  Phone,
  Calendar,
  Shield,
  Building,
  MapPin,
  Edit3,
  Share2
} from 'lucide-react'
import { useForm, useWatch } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { formatDate } from '@/utils/date.utils'
import { updateProfileSchema } from '@/schemas/user.schema'
import type { UpdateProfileFormValues } from '@/schemas/user.schema'
import { useManagerProfile } from './hooks/useManagerProfile'
import { Avatar } from '@/components/ui/Avatar'
import { useFilePreview } from '@/hooks/use-file-preview'
import type {
  UseFormRegister,
  FieldErrors,
  UseFormHandleSubmit
} from 'react-hook-form'
import type {
  UserProfileManagerResponse,
  UPDRoleScopeDto
} from '@/types/user/user.dto'

const { Title, Text } = Typography

const ROLE_LABELS: Record<string, string> = {
  BRAND_ADMIN: 'Quản trị viên thương hiệu',
  CINEMA_MANAGER: 'Quản lý rạp chiếu'
}

function getRoleLabel(roleName: string) {
  return ROLE_LABELS[roleName.toUpperCase()]
}

export function ManagerProfileContainer() {
  const [isEditing, setIsEditing] = useState(false)
  const {
    previewUrl: previewAvatar,
    createPreview,
    clearPreview
  } = useFilePreview()

  const {
    profile,
    isLoading,
    error,
    refetch,
    handleUpdateProfile,
    isUpdatingProfile
  } = useManagerProfile()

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

  const removeAvatarValue = useWatch({ control, name: 'removeAvatar' })
  const displayAvatar = removeAvatarValue
    ? null
    : previewAvatar || profile?.avatarUrl

  // Hàm xử lý thao tác hủy bỏ state edit
  const handleCancelEdit = () => {
    reset()
    clearPreview()
    setIsEditing(false)
  }

  // Hàm xử lý nếu đổi avatar (Pick ảnh trong thư mục máy)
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

  // Hàm xử lý xóa avatar, là nút trash góc dưới bên phải
  // (Nếu xóa avatar đã tải lên thì set cờ remove, không gửi avatar trong dto)
  const handleRemoveAvatar = () => {
    setValue('avatar', undefined, { shouldDirty: true })
    setValue('removeAvatar', true, { shouldDirty: true })
    clearPreview()
    setIsEditing(true)
  }

  // Hàm handle form submit (Gọi mutation từ hook user.profile)
  const onSubmit = async (values: UpdateProfileFormValues) => {
    try {
      await handleUpdateProfile(values, dirtyFields)
      clearPreview()
      setIsEditing(false)
    } catch {
      // Error handled by mutation onError
    }
  }

  if (isLoading) {
    return (
      <div className='w-full'>
        <Card className='rounded-sm border-none shadow-sm'>
          <Skeleton avatar active paragraph={{ rows: 4 }} />
        </Card>
      </div>
    )
  }

  if (error || !profile) {
    return (
      <div className='w-full'>
        <Result
          status='500'
          title='Lỗi tải hồ sơ'
          subTitle='Đã có lỗi xảy ra khi tải hồ sơ quản trị của bạn.'
          extra={
            <Button type='primary' onClick={() => refetch()}>
              Thử lại
            </Button>
          }
        />
      </div>
    )
  }

  return (
    <div className='w-full space-y-6'>
      <ProfileHeader
        profile={profile}
        isEditing={isEditing}
        setIsEditing={setIsEditing}
        displayAvatar={displayAvatar ?? null}
        isUpdatingProfile={isUpdatingProfile}
        handleAvatarChange={handleAvatarChange}
        handleRemoveAvatar={handleRemoveAvatar}
        handleSubmit={handleSubmit}
        onSubmit={onSubmit}
        register={register}
        errors={errors}
        isDirty={isDirty}
        handleCancelEdit={handleCancelEdit}
      />

      <RolePermissions scopes={profile.scopes} />
    </div>
  )
}

//#region ProfileHeader
interface ProfileHeaderProps {
  profile: UserProfileManagerResponse
  isEditing: boolean
  setIsEditing: (val: boolean) => void
  displayAvatar: string | null
  isUpdatingProfile: boolean
  handleAvatarChange: (e: React.ChangeEvent<HTMLInputElement>) => void
  handleRemoveAvatar: () => void
  handleSubmit: UseFormHandleSubmit<UpdateProfileFormValues>
  onSubmit: (values: UpdateProfileFormValues) => void
  register: UseFormRegister<UpdateProfileFormValues>
  errors: FieldErrors<UpdateProfileFormValues>
  isDirty: boolean
  handleCancelEdit: () => void
}

function ProfileHeader({
  profile,
  isEditing,
  setIsEditing,
  displayAvatar,
  isUpdatingProfile,
  handleAvatarChange,
  handleRemoveAvatar,
  handleSubmit,
  onSubmit,
  register,
  errors,
  isDirty,
  handleCancelEdit
}: ProfileHeaderProps) {
  return (
    <div className='w-full rounded-sm overflow-hidden border border-border bg-bg shadow-sm mb-6'>
      <div className='h-32 w-full bg-linear-to-br from-brand-hover via-brand to-tertiary border-b border-border'></div>
      <div className='px-6 pb-6'>
        <form onSubmit={handleSubmit(onSubmit)}>
          <div className='flex flex-col md:flex-row justify-between items-start md:items-end -mt-12 mb-4'>
            <div className='flex items-end gap-5'>
              <Avatar
                src={displayAvatar}
                userName={profile.fullName}
                size={112}
                isLoading={isUpdatingProfile}
                onAvatarChange={handleAvatarChange}
                onRemoveAvatar={handleRemoveAvatar}
              />
              <div className='pb-2'>
                {isEditing ? (
                  <div className='flex flex-col gap-1 mb-1'>
                    <input
                      {...register('fullName')}
                      placeholder='Họ và tên'
                      className='rounded-sm border border-border  px-3 py-1.5 text-lg font-semibold text-text outline-none focus:border-brand'
                    />
                    {errors.fullName && (
                      <span className='text-xs text-error-500'>
                        {errors.fullName.message}
                      </span>
                    )}
                  </div>
                ) : (
                  <div className='flex items-center gap-3 mb-1'>
                    <h2 className='text-2xl font-bold text-text m-0'>
                      {profile.fullName}
                    </h2>
                  </div>
                )}
              </div>
            </div>

            <div className='flex gap-2 mt-4 md:mt-0 pb-2'>
              {isEditing ? (
                <>
                  <Button
                    type='primary'
                    htmlType='submit'
                    loading={isUpdatingProfile}
                    disabled={!isDirty}
                    className='rounded-sm flex items-center gap-2'
                  >
                    Lưu
                  </Button>
                  <Button
                    onClick={handleCancelEdit}
                    disabled={isUpdatingProfile}
                    className='rounded-sm  text-text hover:bg-bg border border-border flex items-center gap-2'
                  >
                    Hủy
                  </Button>
                </>
              ) : (
                <>
                  <Button
                    onClick={() => setIsEditing(true)}
                    className='rounded-sm  text-text hover:bg-bg border border-border flex items-center gap-2 shadow-none'
                  >
                    <Edit3 className='h-4 w-4' /> Chỉnh sửa hồ sơ
                  </Button>
                  <Button className='rounded-sm  text-text hover:bg-bg border border-border flex items-center gap-2 shadow-none'>
                    <Share2 className='h-4 w-4' /> Chia sẻ
                  </Button>
                </>
              )}
            </div>
          </div>

          <div className='border-t border-border my-4'></div>

          <div className='flex flex-wrap items-center gap-y-2 gap-x-6 text-sm text-text-muted'>
            <div className='flex items-center gap-2'>
              <Mail className='h-4 w-4' />
              <span>{profile.email}</span>
            </div>

            <div className='flex items-center gap-2'>
              <Phone className='h-4 w-4' />
              {isEditing ? (
                <div className='flex items-center gap-2'>
                  <input
                    {...register('phone')}
                    placeholder='Số điện thoại'
                    className='rounded-sm border border-border  px-2 py-0.5 text-sm text-text outline-none'
                  />
                  {errors.phone && (
                    <span className='text-xs text-error-500'>
                      {errors.phone.message}
                    </span>
                  )}
                </div>
              ) : (
                <span>{profile.phone || 'Chưa cập nhật'}</span>
              )}
            </div>

            <div className='flex items-center gap-2'>
              <Calendar className='h-4 w-4' />
              <span>Tham gia {formatDate(profile.createdAt)}</span>
            </div>
          </div>
        </form>
      </div>
    </div>
  )
}

//#region RolePermission
function RolePermissions({ scopes }: { scopes: UPDRoleScopeDto[] }) {
  return (
    <div className='space-y-4'>
      <Title level={4} className='mb-2 text-text px-1'>
        Vai trò & Phân quyền ({scopes.length})
      </Title>

      <div className='grid grid-cols-1 gap-6'>
        {scopes.map((scope, index) => (
          <Card
            key={index}
            className='rounded-sm shadow-sm border border-border hover:shadow-md transition-shadow'
            title={
              <div className='flex items-center gap-2 py-1'>
                <Shield size={18} className='text-brand' />
                <span className='font-bold text-text'>
                  {getRoleLabel(scope.roleName)}
                </span>
              </div>
            }
          >
            <div className='bg-brand/5 grid grid-cols-1 md:grid-cols-2 gap-y-6 md:gap-x-0 rounded-sm p-5 border border-brand/20 w-full h-fit'>
              {/* Box bên trái: Phạm vi quản lý */}
              <div className='md:pr-6'>
                <div className='flex items-center gap-2 mb-3'>
                  <Building size={16} className='text-brand' />
                  <Text strong className='text-text font-bold'>
                    Phạm vi quản lý
                  </Text>
                </div>

                {scope.brand && (
                  <div className='flex items-center gap-3 bg-bg rounded-sm p-3 shadow-xs border border-border/50'>
                    <div className='w-10 h-10 rounded-sm border border-border flex items-center justify-center overflow-hidden  shrink-0'>
                      {scope.brand.logoUrl ? (
                        <img
                          src={scope.brand.logoUrl}
                          alt={scope.brand.name}
                          className='w-full h-full object-cover'
                        />
                      ) : (
                        <Building size={20} className='text-text-muted' />
                      )}
                    </div>
                    <div>
                      <Text className='text-xs text-text-muted block'>
                        Thương hiệu
                      </Text>
                      <Text strong className='text-text'>
                        {scope.brand.name}
                      </Text>
                    </div>
                  </div>
                )}

                {scope.cinema && (
                  <div className='flex items-center gap-3 bg-bg rounded-sm p-3 shadow-xs border border-border/50 mt-2'>
                    <div className='w-10 h-10 rounded-sm border border-border flex items-center justify-center overflow-hidden  shrink-0'>
                      {scope.cinema.logoUrl ? (
                        <img
                          src={scope.cinema.logoUrl}
                          alt={scope.cinema.name}
                          className='w-full h-full object-cover'
                        />
                      ) : (
                        <MapPin size={20} className='text-text-muted' />
                      )}
                    </div>
                    <div>
                      <Text className='text-xs text-text-muted block'>
                        Rạp chiếu
                      </Text>
                      <Text strong className='text-text'>
                        {scope.cinema.name}
                      </Text>
                    </div>
                  </div>
                )}
              </div>

              {/* Box bên phải: Danh sách quyền hạn */}
              <div
                className={
                  scope.brand || scope.cinema
                    ? 'md:border-l md:border-border/50 md:pl-6 h-full'
                    : ''
                }
              >
                <div className='flex items-center gap-2 mb-3'>
                  <Shield size={16} className='text-brand' />
                  <Text strong className='text-text font-bold'>
                    Danh sách quyền hạn
                  </Text>
                </div>
                <div className='grid grid-cols-1 sm:grid-cols-2 gap-2'>
                  {scope.permissions.map((perm) => (
                    <Tag
                      key={perm.code}
                      className='m-0 py-1.5 px-3 bg-bg dark:bg-neutral-800 border !border-border text-text rounded-sm flex items-center gap-1.5 w-full justify-start'
                    >
                      <span className='font-medium text-xs md:text-sm'>
                        {perm.description}
                      </span>
                    </Tag>
                  ))}
                </div>
              </div>
            </div>
          </Card>
        ))}
      </div>
    </div>
  )
}
