import { useState } from 'react'
import { Layout, Menu, Button, Tooltip } from 'antd'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import {
  Film,
  Building2,
  CalendarDays,
  FileText,
  Clapperboard,
  CheckSquare,
  LogOut,
  ChevronLeft,
  ChevronRight,
  Map
} from 'lucide-react'
import { useAuthStore, selectUser, selectUserRole } from '@/store'
import { logout as logoutApi } from '@/api/auth.api'
import { ROUTES } from '@/constants/routes.constants'
import type { UserRole } from '@/types/auth.types'

const { Sider } = Layout

type MenuItem = {
  key: string
  icon: React.ReactNode
  label: React.ReactNode
  children?: MenuItem[]
}

function buildNavItems(role: UserRole | undefined): MenuItem[] {
  const cinemaOpsItems: MenuItem[] = [
    {
      key: ROUTES.MANAGE.SCREENINGS,
      icon: <Clapperboard size={16} />,
      label: <Link to={ROUTES.MANAGE.SCREENINGS}>Suất chiếu</Link>
    },
    {
      key: ROUTES.MANAGE.ROOMS,
      icon: <Map size={16} />,
      label: <Link to={ROUTES.MANAGE.ROOMS}>Phòng chiếu</Link>
    },
    {
      key: ROUTES.MANAGE.EVENTS,
      icon: <CalendarDays size={16} />,
      label: <Link to={ROUTES.MANAGE.EVENTS}>Sự kiện</Link>
    }
  ]

  const brandItems: MenuItem[] = [
    {
      key: ROUTES.MANAGE.CINEMAS,
      icon: <Building2 size={16} />,
      label: <Link to={ROUTES.MANAGE.CINEMAS}>Chi nhánh rạp</Link>
    },
    {
      key: ROUTES.MANAGE.MOVIES,
      icon: <Film size={16} />,
      label: <Link to={ROUTES.MANAGE.MOVIES}>Phim brand</Link>
    },
    {
      key: ROUTES.MANAGE.KYB,
      icon: <FileText size={16} />,
      label: <Link to={ROUTES.MANAGE.KYB}>Hồ sơ / KYB</Link>
    }
  ]

  const adminItems: MenuItem[] = [
    {
      key: ROUTES.ADMIN.BRANDS,
      icon: <CheckSquare size={16} />,
      label: <Link to={ROUTES.ADMIN.BRANDS}>Duyệt Brand</Link>
    },
    {
      key: ROUTES.ADMIN.KYB,
      icon: <CheckSquare size={16} />,
      label: <Link to={ROUTES.ADMIN.KYB}>Duyệt KYB</Link>
    },
    {
      key: ROUTES.ADMIN.MOVIES,
      icon: <Film size={16} />,
      label: <Link to={ROUTES.ADMIN.MOVIES}>Quản lý Phim</Link>
    }
  ]

  if (role === 'CINEMA_MANAGER') {
    return cinemaOpsItems
  }

  if (role === 'BRAND_ADMIN') {
    return [...brandItems, ...cinemaOpsItems]
  }

  if (role === 'SUPER_ADMIN') {
    return [...adminItems, ...brandItems, ...cinemaOpsItems]
  }

  return []
}

const ROLE_LABELS: Record<UserRole, string> = {
  MEMBER: 'Thành viên',
  CINEMA_MANAGER: 'Quản lý Rạp',
  BRAND_ADMIN: 'Quản lý Brand',
  SUPER_ADMIN: 'Super Admin'
}

export default function DashboardSidebar() {
  const [collapsed, setCollapsed] = useState(false)
  const location = useLocation()
  const navigate = useNavigate()
  const user = useAuthStore(selectUser)
  const role = useAuthStore(selectUserRole)
  const logoutStore = useAuthStore((s) => s.logout)

  const navItems = buildNavItems(role)
  const selectedKey = location.pathname

  const handleLogout = async () => {
    try {
      await logoutApi()
    } finally {
      logoutStore()
      navigate(ROUTES.AUTH.LOGIN, { replace: true })
    }
  }

  return (
    <Sider
      collapsible
      collapsed={collapsed}
      trigger={null}
      width={240}
      collapsedWidth={64}
      className='relative flex flex-col border-r border-gray-200 bg-white'
      style={{ background: '#fff' }}
    >
      {/* Logo + Brand name */}
      <div className='flex h-14 items-center justify-between border-b border-gray-200 px-4'>
        {!collapsed && (
          <Link
            to={ROUTES.HOME}
            className='text-base font-bold text-blue-600 no-underline'
          >
            OMoTickBS
          </Link>
        )}
        <Button
          type='text'
          size='small'
          icon={
            collapsed ? <ChevronRight size={16} /> : <ChevronLeft size={16} />
          }
          onClick={() => setCollapsed(!collapsed)}
          aria-label={collapsed ? 'Mở rộng menu' : 'Thu gọn menu'}
          className='ml-auto'
        />
      </div>

      {/* Role badge */}
      {!collapsed && role && (
        <div className='px-4 py-2'>
          <span className='inline-block rounded-full bg-blue-50 px-2 py-0.5 text-xs font-medium text-blue-600'>
            {ROLE_LABELS[role]}
          </span>
        </div>
      )}

      {/* Navigation */}
      <Menu
        mode='inline'
        selectedKeys={[selectedKey]}
        inlineCollapsed={collapsed}
        items={navItems}
        className='flex-1 border-none'
        style={{ border: 'none' }}
      />

      {/* User footer */}
      <div className='border-t border-gray-200 p-3'>
        {collapsed ? (
          <Tooltip
            title={`${user?.fullName} — ${role && ROLE_LABELS[role]}`}
            placement='right'
          >
            <Button
              type='text'
              danger
              icon={<LogOut size={16} />}
              onClick={handleLogout}
              aria-label='Đăng xuất'
              className='w-full'
            />
          </Tooltip>
        ) : (
          <div className='flex items-center justify-between gap-2'>
            <div className='min-w-0'>
              <p className='truncate text-sm font-medium text-gray-800'>
                {user?.fullName}
              </p>
              <p className='truncate text-xs text-gray-400'>{user?.email}</p>
            </div>
            <Tooltip title='Đăng xuất'>
              <Button
                type='text'
                danger
                icon={<LogOut size={16} />}
                onClick={handleLogout}
                aria-label='Đăng xuất'
              />
            </Tooltip>
          </div>
        )}
      </div>
    </Sider>
  )
}
