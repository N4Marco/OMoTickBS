import { useAuthStore, selectUser, selectUserRole } from '@/store'

const ROLE_GREETING: Record<string, string> = {
  CINEMA_MANAGER: 'Quản lý Rạp',
  BRAND_ADMIN: 'Quản lý Brand',
  SUPER_ADMIN: 'Super Admin'
}

/**
 * Trang tổng quan Dashboard — điểm vào chính sau khi đăng nhập với vai trò quản lý.
 */
export default function DashboardPage() {
  const user = useAuthStore(selectUser)
  const role = useAuthStore(selectUserRole)
  const roleLabel = role ? (ROLE_GREETING[role] ?? role) : ''

  return (
    <div>
      <h1 className='mb-1 text-2xl font-semibold text-gray-900'>
        Xin chào, {user?.fullName}
      </h1>
      <p className='text-sm text-gray-500'>
        Bạn đang đăng nhập với vai trò <strong>{roleLabel}</strong>.
      </p>
    </div>
  )
}
