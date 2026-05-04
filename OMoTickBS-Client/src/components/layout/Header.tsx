import { Link, useNavigate } from 'react-router-dom'
import { Button, Dropdown } from 'antd'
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
import { faviconTrans } from '@/assets'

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
          className='flex items-center gap-2 text-lg font-bold text-[#1f324d] no-underline'
        >
          <img
            src={faviconTrans}
            alt='OMoTickBS'
            className='h-12 w-12 object-contain'
          />
          OMoTickBS
        </Link>
        <div className='h-8 w-px bg-gray-200' />

        <LocationSelector />

        {/* Nav links */}
        <nav className='flex items-center gap-4 text-sm text-gray-700'>
          <Link to={ROUTES.MOVIES.LIST}>Phim</Link>
          <Link to={ROUTES.CINEMAS.LIST}>Rạp phim</Link>

          {isAuthenticated && (
            <>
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
      </div>

      {/* Auth actions */}
      <div className='flex items-center gap-2'>
        {isAuthenticated ? (
          <>
            <span className='text-sm text-gray-500'>{user?.fullName}</span>
            <Dropdown
              menu={{
                items: [
                  {
                    key: 'profile',
                    label: <Link to={ROUTES.PROFILE}>Tài khoản</Link>
                  },
                  {
                    key: 'logout',
                    danger: true,
                    label: 'Đăng xuất',
                    onClick: handleLogout
                  }
                ]
              }}
              placement='bottomRight'
              trigger={['click']}
            >
              <div className='cursor-pointer rounded-full border-2 border-transparent transition-all hover:border-blue-500'>
                <img
                  src={
                    user?.avatarUrl ||
                    `https://ui-avatars.com/api/?name=${encodeURIComponent(
                      user?.fullName || 'User'
                    )}&background=1f324d&color=fff`
                  }
                  alt={user?.fullName || 'Avatar'}
                  className='h-9 w-9 rounded-full object-cover shadow-sm'
                />
              </div>
            </Dropdown>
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
