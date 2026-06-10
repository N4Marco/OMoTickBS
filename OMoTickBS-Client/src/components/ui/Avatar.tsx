import { useRef } from 'react'
import { useMediaPreview } from '@/components/ui/MediaPreviewProvider'
import { Camera, Trash2 } from 'lucide-react'
import { Spin } from 'antd'
import { getNameInitials } from '@/utils/user.utils'

interface AvatarProps {
  src?: string | null
  userName: string
  size?: number
  className?: string
  allowPreview?: boolean
  isLoading?: boolean
  onAvatarChange?: (e: React.ChangeEvent<HTMLInputElement>) => void
  onRemoveAvatar?: () => void
}

export function Avatar({
  src,
  userName = '',
  size = 96,
  className = '',
  allowPreview = true,
  isLoading = false,
  onAvatarChange,
  onRemoveAvatar
}: AvatarProps) {
  const { showPreview } = useMediaPreview()
  const avatarInputRef = useRef<HTMLInputElement>(null)

  const handleAvatarClick = () => {
    if (src && allowPreview) {
      showPreview(src)
    }
  }

  const fontSize = Math.max(12, Math.floor(size * 0.35))
  const btnClass = size >= 112 ? 'h-9 w-9' : 'h-8 w-8'
  const iconClass = size >= 112 ? 'h-4 w-4' : 'h-3.5 w-3.5'

  return (
    <div className='relative inline-block'>
      <div
        className={`overflow-hidden rounded-full bg-bg border border-border-strong flex items-center justify-center transition-all duration-300 ${className}`}
        style={{
          width: size,
          height: size
        }}
        onClick={handleAvatarClick}
      >
        {src ? (
          <img
            src={src}
            className='cursor-pointer w-full h-full object-cover'
          />
        ) : (
          <div
            className='font-bold uppercase select-none text-brand'
            style={{ fontSize: `${fontSize}px` }}
          >
            {getNameInitials(userName)}
          </div>
        )}
      </div>

      <input
        ref={avatarInputRef}
        type='file'
        accept='image/*'
        className='hidden'
        onChange={onAvatarChange}
      />

      {src && onRemoveAvatar && (
        <button
          type='button'
          onClick={(e) => {
            e.stopPropagation()
            onRemoveAvatar()
          }}
          disabled={isLoading}
          className={`absolute bottom-0 left-0 flex items-center justify-center rounded-full border-2 border-bg bg-error-500 text-text-inverse transition-transform duration-200 hover:scale-110 disabled:cursor-not-allowed disabled:opacity-60 cursor-pointer z-10 ${btnClass}`}
          title='Xóa ảnh đại diện'
        >
          <Trash2 className={iconClass} />
        </button>
      )}

      {onAvatarChange && (
        <button
          type='button'
          onClick={(e) => {
            e.stopPropagation()
            avatarInputRef.current?.click()
          }}
          disabled={isLoading}
          className={`absolute bottom-0 right-0 flex items-center justify-center rounded-full border-2 border-bg bg-brand text-text-inverse transition-transform duration-200 hover:scale-110 disabled:cursor-not-allowed disabled:opacity-60 cursor-pointer z-10 ${btnClass}`}
          title='Thay ảnh đại diện'
        >
          {isLoading ? <Spin size='small' /> : <Camera className={iconClass} />}
        </button>
      )}
    </div>
  )
}
