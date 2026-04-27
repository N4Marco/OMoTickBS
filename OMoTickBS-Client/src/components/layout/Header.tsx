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
import { LocationSelector } from '@/components/shared/LocationSelector/LocationSelector'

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
    <header className='sticky top-0 z-50 flex h-16 items-center justify-between border-b border-gray-200 bg-white px-6 py-2 shadow-sm'>
      <div className='flex items-center gap-6'>
        <Link
          to={ROUTES.HOME}
          className='text-lg font-bold text-blue-600 no-underline'
        >
          OMoTickBS
        </Link>
        <div className='h-8 w-px bg-gray-200' />
        <LocationSelector />
      </div>

      {/* Nav links */}
      <nav className='flex items-center gap-4 text-sm text-gray-700'>
        <Link to={ROUTES.MOVIES.LIST}>Phim</Link>
        <Link to={ROUTES.CINEMAS.LIST}>Rạp phim</Link>

        {isAuthenticated && (
          <>
            <Link to={ROUTES.PROFILE}>Tài khoản</Link>
            <Link to={ROUTES.TICKETS}>Vé của tôi</Link>
            <Link to={ROUTES.LOYALTY}>Điểm thưởng</Link>
            {role === 'BRAND_ADMIN' && (
              <Link to={ROUTES.MANAGE.BRAND_ONBOARDING}>Hồ sơ Brand</Link>
            )}
          </>
        )}

        <Link
          to={resolveManagementRoute(role)}
          className='font-medium text-blue-600'
        >
          {resolveManagementLabel(role)}
        </Link>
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

// ─── Route helpers ────────────────────────────────────────────────────────────
function resolveManagementRoute(role: UserRole | undefined): string {
  if (role === 'TICKET_STAFF') {
    return ROUTES.MANAGE.POS
  }

  if (role === 'CINEMA_MANAGER') {
    return ROUTES.MANAGE.SCREENINGS
  }

  if (role === 'BRAND_ADMIN') {
    return ROUTES.MANAGE.CINEMAS
  }

  if (role === 'SUPER_ADMIN') {
    return ROUTES.ADMIN.BRANDS
  }

  return ROUTES.MANAGE.BRAND_ONBOARDING
}

// ─── Role helpers ────────────────────────────────────────────────────────────
function resolveManagementLabel(role: UserRole | undefined): string {
  if (role === 'TICKET_STAFF') {
    return 'POS bán vé'
  }

  if (role === 'CINEMA_MANAGER') {
    return 'Quản lý cinema'
  }

  if (role === 'BRAND_ADMIN') {
    return 'Quản lý brand'
  }

  if (role === 'SUPER_ADMIN') {
    return 'Quản lý hệ thống'
  }

  return 'Đăng ký brand'
}
