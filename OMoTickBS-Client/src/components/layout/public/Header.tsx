import { Link } from 'react-router-dom'
import { Dropdown } from 'antd'
import { useAuth } from '@/components/domain/auth/hooks/useAuth'
import { useAuthStore } from '@/store/auth.store'
import { ROUTES } from '@/constants/routes.constants'
import type { UserRole } from '@/types/auth/auth.dto'
import { LocationSelector } from '@/components/shared/LocationSelector/LocationSelector'
import { Avatar } from '@/components/ui/Avatar'

/**
 * Header điều hướng toàn cục với Glacier Glassmorphism style.
 * Logo dự án đã được bỏ theo yêu cầu thiết kế.
 */
export default function Header() {
  const { user, role, isAuthenticated, handleLogout } = useAuth()
  const setAuthModalOpen = useAuthStore((s) => s.setAuthModalOpen)
  const setAuthMode = useAuthStore((s) => s.setAuthMode)

  return (
    <header className='sticky top-0 z-50 flex h-16 items-center justify-between px-6 py-2 bg-surface/85 backdrop-blur-md border-b border-border shadow-xs'>
      {/* Left: Brand + Divider + Location + Nav */}
      <div className='flex items-center gap-6'>
        {/* Brand name — sans logo */}
        <Link
          to={ROUTES.HOME}
          className='inline-block text-[26px] letter font-extrabold tracking-[-0.02em] no-underline text-brand font-display'
        >
          OMoTickBS
        </Link>

        <div className='h-5 w-px bg-border' />

        <LocationSelector />

        {/* Nav links */}
        <nav className='flex items-center gap-4 text-[14px] font-sans text-black tracking-wider'>
          <Link
            to={ROUTES.HOME}
            className='no-underline transition-colors hover:text-brand text-text-muted'
          >
            Trang chủ
          </Link>
          <Link
            to={ROUTES.MOVIES.LIST}
            className='no-underline transition-colors hover:text-brand text-text-muted'
          >
            Phim
          </Link>
          <Link
            to={ROUTES.CINEMAS.LIST}
            className='no-underline transition-colors hover:text-brand text-text-muted'
          >
            Rạp phim
          </Link>
          <Link
            to={ROUTES.EVENTS}
            className='no-underline transition-colors hover:text-brand text-text-muted'
          >
            Sự kiện
          </Link>

          <Link
            to={resolveManagementRoute(role)}
            className='no-underline font-semibold transition-colors text-brand hover:text-brand-hover'
          >
            {resolveManagementLabel(role)}
          </Link>
        </nav>
      </div>

      {/* Right: Auth actions */}
      <div className='flex items-center gap-3'>
        {isAuthenticated ? (
          <>
            <span className='text-sm text-text-muted'>{user?.fullName}</span>
            <Dropdown
              menu={{
                items: [
                  {
                    key: 'profile',
                    label: <Link to={ROUTES.PROFILE}>Tài khoản</Link>
                  },
                  {
                    key: 'tickets',
                    label: <Link to={ROUTES.TICKETS}>Vé của tôi</Link>
                  },
                  {
                    key: 'loyalty',
                    label: <Link to={ROUTES.LOYALTY}>Điểm thưởng</Link>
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
              <div className='cursor-pointer rounded-full transition-all p-1'>
                <Avatar
                  src={user?.avatarUrl}
                  userName={user?.fullName || ''}
                  size={32}
                  allowPreview={false}
                />
              </div>
            </Dropdown>
          </>
        ) : (
          <>
            <button
              onClick={() => {
                setAuthMode('login')
                setAuthModalOpen(true)
              }}
              className='rounded-sm px-3.5 py-1.5 text-xs uppercase tracking-wider no-underline transition-all border border-border-strong hover:bg-brand-subtle hover:text-brand cursor-pointer'
            >
              Đăng nhập
            </button>
            <button
              onClick={() => {
                setAuthMode('register')
                setAuthModalOpen(true)
              }}
              className='rounded-sm px-3.5 py-1.5 text-xs uppercase tracking-wider no-underline transition-all bg-brand text-white hover:bg-brand-hover hover:opacity-95 shadow-xs cursor-pointer'
            >
              Đăng ký
            </button>
          </>
        )}
      </div>
    </header>
  )
}

// ─── Route helpers ────────────────────────────────────────────────────────────
function resolveManagementRoute(role: UserRole | undefined): string {
  if (role === 'TICKET_STAFF') return ROUTES.MANAGE.POS
  if (role === 'CINEMA_MANAGER') return ROUTES.MANAGE.SCREENINGS
  if (role === 'BRAND_ADMIN') return ROUTES.MANAGE.CINEMAS
  if (role === 'SUPER_ADMIN') return ROUTES.ADMIN.BRANDS
  return ROUTES.MANAGE.BRAND_KYB
}

// ─── Role helpers ─────────────────────────────────────────────────────────────
function resolveManagementLabel(role: UserRole | undefined): string {
  if (role === 'TICKET_STAFF') return 'POS bán vé'
  if (role === 'CINEMA_MANAGER') return 'Quản lý cinema'
  if (role === 'BRAND_ADMIN') return 'Quản lý brand'
  if (role === 'SUPER_ADMIN') return 'Quản lý hệ thống'
  return 'Đăng ký brand'
}
