import { Link, useNavigate } from 'react-router-dom'
import { Button } from 'antd'
import {
  useAuthStore,
  selectUser,
  selectUserRole,
  selectIsAuthenticated
} from '@/store'
import { logout as logoutApi } from '@/api/auth.api'
import { ROUTES } from '@/constants/routes.constants'
import type { UserRole } from '@/types/auth.types'

/**
 * Header điều hướng toàn cục. Hiển thị các liên kết theo vai trò và nút đăng xuất.
 */
export default function Header() {
  const user = useAuthStore(selectUser)
  const role = useAuthStore(selectUserRole)
  const isAuthenticated = useAuthStore(selectIsAuthenticated)
  const logoutStore = useAuthStore((s) => s.logout)
  const navigate = useNavigate()

  const handleLogout = async () => {
    try {
      await logoutApi()
    } finally {
      logoutStore()
      navigate(ROUTES.AUTH.LOGIN, { replace: true })
    }
  }

  return (
    <header className='sticky top-0 z-50 flex h-14 items-center justify-between border-b border-gray-200 bg-white px-6 shadow-sm'>
      {/* Logo */}
      <Link
        to={ROUTES.HOME}
        className='text-lg font-bold text-blue-600 no-underline'
      >
        OMoTickBS
      </Link>

      {/* Nav links */}
      <nav className='flex items-center gap-4 text-sm text-gray-700'>
        <Link to={ROUTES.MOVIES.LIST}>Phim</Link>

        {isAuthenticated && (
          <>
            <Link to={ROUTES.PROFILE}>Tài khoản</Link>
            <Link to={ROUTES.TICKETS}>Vé của tôi</Link>
            <Link to={ROUTES.LOYALTY}>Điểm thưởng</Link>
          </>
        )}

        {hasManageAccess(role) && (
          <Link to={ROUTES.MANAGE.SCREENINGS}>Quản lý</Link>
        )}

        {hasBrandAccess(role) && (
          <Link to={ROUTES.MANAGE.CINEMAS}>Chuỗi rạp</Link>
        )}

        {role === 'SUPER_ADMIN' && <Link to={ROUTES.ADMIN.KYB}>Admin</Link>}
      </nav>

      {/* Auth actions */}
      <div className='flex items-center gap-2'>
        {isAuthenticated ? (
          <>
            <span className='text-sm text-gray-500'>{user?.fullName}</span>
            <Button size='small' onClick={handleLogout}>
              Đăng xuất
            </Button>
          </>
        ) : (
          <>
            <Link to={ROUTES.AUTH.LOGIN}>
              <Button size='small'>Đăng nhập</Button>
            </Link>
            <Link to={ROUTES.AUTH.REGISTER}>
              <Button type='primary' size='small'>
                Đăng ký
              </Button>
            </Link>
          </>
        )}
      </div>
    </header>
  )
}

// ─── Role helpers ────────────────────────────────────────────────────────────

function hasManageAccess(role: UserRole | undefined): boolean {
  return (
    role === 'CINEMA_MANAGER' ||
    role === 'BRAND_ADMIN' ||
    role === 'SUPER_ADMIN'
  )
}

function hasBrandAccess(role: UserRole | undefined): boolean {
  return role === 'BRAND_ADMIN' || role === 'SUPER_ADMIN'
}
