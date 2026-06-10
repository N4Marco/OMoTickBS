import { useState } from 'react'
import { Link } from 'react-router-dom'
import { Button, Dropdown } from 'antd'
import { useUiStore } from '@/store/ui.store'
import { Search, Plus, Sun, Moon, Palette, Bell } from 'lucide-react'
import { useAuth } from '@/components/domain/auth/hooks/useAuth'
import { ROUTES } from '@/constants/routes.constants'
import { ThemeCustomizerDrawer } from './ThemeCustomizerDrawer'
import faviconTrans from '@/assets/images/omotickbs-logo-trans.png'
import { Avatar } from '@/components/ui/Avatar'

const NOTIFICATIONS = [
  {
    id: 1,
    title: 'Vé xem phim đã được thanh toán',
    time: '5 phút trước',
    desc: 'Giao dịch vé #12093 thành công.'
  },
  {
    id: 2,
    title: 'Yêu cầu KYB mới',
    time: '15 phút trước',
    desc: 'Cinema Lotte Tây Hồ gửi hồ sơ duyệt.'
  },
  {
    id: 3,
    title: 'Báo cáo doanh thu',
    time: '1 giờ trước',
    desc: 'Doanh thu tuần này tăng 12.5%.'
  },
  {
    id: 4,
    title: 'Cảnh báo hệ thống',
    time: '2 giờ trước',
    desc: 'Bộ nhớ đệm Redis đạt ngưỡng 85%.'
  },
  {
    id: 5,
    title: 'Phản hồi từ khách hàng',
    time: '3 giờ trước',
    desc: 'Có 5 đánh giá mới về cụm rạp CGV.'
  },
  {
    id: 6,
    title: 'Khuyến mãi đã phê duyệt',
    time: '5 giờ trước',
    desc: 'Chiến dịch giảm giá vé 20% đã kích hoạt.'
  },
  {
    id: 7,
    title: 'Yêu cầu rút tiền',
    time: '1 ngày trước',
    desc: 'Yêu cầu đối soát doanh thu Cinema BHD.'
  },
  {
    id: 8,
    title: 'Thông tin bảo trì',
    time: '2 ngày trước',
    desc: 'Hệ thống POS sẽ bảo trì vào 02:00 ngày mai.'
  },
  {
    id: 9,
    title: 'Tài khoản nhân viên',
    time: '2 ngày trước',
    desc: 'Tài khoản nhân viên bán vé mới đã tạo.'
  },
  {
    id: 10,
    title: 'Phòng chiếu mới',
    time: '3 ngày trước',
    desc: 'Rạp IMAX Lotte Liễu Giai sẵn sàng.'
  }
]

interface DashboardHeaderProps {
  sidebarCollapsed: boolean
}
export default function DashboardHeader({
  sidebarCollapsed
}: DashboardHeaderProps) {
  const { user, role, handleLogout } = useAuth()
  const { theme, setTheme } = useUiStore()

  const [isCustomizerOpen, setIsCustomizerOpen] = useState(false)
  const isDark =
    theme === 'dark' ||
    (theme === 'system' &&
      window.matchMedia('(prefers-color-scheme: dark)').matches)

  return (
    <>
      {/* ── Full Width Dashboard Header ───────────────────────────────── */}
      <div className='flex h-16 bg-surface select-none relative z-40 shrink-0 w-full'>
        {/* Left Section: Brand Logo */}
        <div
          className={`h-full border-b border-r border-border bg-surface flex items-center transition-all duration-200 shrink-0 ${
            sidebarCollapsed ? 'w-16 justify-center' : 'w-65 px-4'
          }`}
        >
          <div
            className={`flex items-center gap-2 ${sidebarCollapsed ? 'justify-center w-full' : ''}`}
          >
            <img
              src={faviconTrans}
              alt='OMoTickBS'
              className='h-9 w-9 object-contain shrink-0'
            />
            {!sidebarCollapsed && (
              <div className='flex flex-col text-left font-display'>
                <span className='font-black text-sm text-text tracking-wide uppercase mt-1 leading-tight'>
                  OMoTickBS
                </span>
                <span className='text-[10px] font-bold text-neutral-400 tracking-wider uppercase mt-0.5 font-mono'>
                  DASHBOARD
                </span>
              </div>
            )}
          </div>
        </div>

        {/* Middle Section: Search and Action Button */}
        <div className='flex-1 flex items-center justify-between px-6 border-b border-border bg-surface min-w-0'>
          {/* Mock Search input */}
          <div
            onClick={() => alert('Tính năng tìm kiếm (Placeholder)')}
            className='flex items-center gap-2 /85 border border-border hover: hover:border-border-strong transition-all rounded-sm px-3 py-1.5 w-64 cursor-text select-none group shrink-0'
          >
            <Search
              size={14}
              className='text-text-muted group-hover:text-text transition-colors'
            />
            <span className='text-xs text-text-muted group-hover:text-text flex-1 text-left'>
              Tìm kiếm...
            </span>
            <span className='text-[10px] font-bold text-text-muted bg-bg border border-border shadow-xs px-1.5 py-0.5 rounded-sm font-mono'>
              ⌘K
            </span>
          </div>

          {/* New Order Button */}
          <Button
            type='primary'
            onClick={() => alert('Tạo đơn hàng mới (Placeholder)')}
          >
            <Plus size={14} />
            <span className='text-xs font-display'>New Order</span>
          </Button>
        </div>

        {/* Right Section: Tooling Icons and Avatar */}
        <div className='flex items-center gap-3.5 px-6 border-b border-border bg-surface shrink-0'>
          {/* 1. Theme switch Day/Night */}
          <button
            onClick={() => setTheme(isDark ? 'light' : 'dark')}
            className='cursor-pointer flex h-10 w-10 items-center justify-center rounded-full text-text-muted hover: hover:text-text relative overflow-hidden border-0'
            aria-label='Toggle dark mode'
          >
            <Sun
              size={18}
              className={`absolute transition-all duration-500 text-warning-500 fill-warning-500 ${
                isDark
                  ? 'rotate-90 scale-0 opacity-0'
                  : 'rotate-0 scale-100 opacity-100'
              }`}
            />
            <Moon
              size={18}
              className={`absolute transition-all duration-500 text-brand fill-brand ${
                isDark
                  ? 'rotate-0 scale-100 opacity-100'
                  : '-rotate-90 scale-0 opacity-0'
              }`}
            />
          </button>

          {/* 2. Theme customizer drawer trigger */}
          <button
            onClick={() => setIsCustomizerOpen(true)}
            className='cursor-pointer flex h-10 w-10 items-center justify-center rounded-full text-brand hover: hover:text-brand-hover transition-all border-0'
            aria-label='Open theme settings'
          >
            <Palette size={18} />
          </button>

          {/* 3. Notifications dropdown */}
          <Dropdown
            popupRender={() => (
              <div className='w-80 bg-surface rounded-sm shadow-lg border border-border overflow-hidden flex flex-col'>
                <div className='px-4 py-3 border-b border-border flex items-center justify-between '>
                  <span className='font-bold text-text text-xs'>
                    Thông báo mới
                  </span>
                  <span className='text-[10px] font-bold text-brand bg-brand/10 px-2 py-0.5 rounded-full'>
                    10 chưa đọc
                  </span>
                </div>
                <div className='max-h-72 overflow-y-auto divide-y divide-border show-scrollbar'>
                  {NOTIFICATIONS.map((n) => (
                    <div
                      key={n.id}
                      className='px-4 py-2.5 hover: transition-colors cursor-pointer text-left'
                    >
                      <div className='flex items-start justify-between gap-2'>
                        <span className='font-semibold text-xs text-text leading-snug'>
                          {n.title}
                        </span>
                        <span className='text-[9px] text-text-subtle shrink-0 mt-0.5'>
                          {n.time}
                        </span>
                      </div>
                      <p className='text-[11px] text-text-muted mt-0.5 line-clamp-1'>
                        {n.desc}
                      </p>
                    </div>
                  ))}
                </div>
                <div className='border-t border-border p-2 text-center '>
                  <Link
                    to={ROUTES.SYSTEM.NOTIFICATION}
                    className='w-full text-xs font-bold text-brand hover:text-brand-hover transition-colors py-1.5 cursor-pointer block text-center border-0 no-underline'
                  >
                    Xem tất cả thông báo
                  </Link>
                </div>
              </div>
            )}
            trigger={['click']}
            placement='bottomRight'
          >
            <button
              className='cursor-pointer flex h-10 w-10 items-center justify-center rounded-full text-text-muted hover: hover:text-text transition-all relative border-0'
              aria-label='Notifications'
            >
              <Bell size={18} />
              <span className='absolute top-2 right-2 h-2 w-2 rounded-full bg-error-500 border border-bg' />
            </button>
          </Dropdown>

          {/* 4. Avatar Dropdown */}
          <Dropdown
            popupRender={() => (
              <div className='w-56 px-1 bg-surface rounded-sm shadow-lg border border-border overflow-hidden py-1'>
                <div className='px-2 py-3 border-b border-border text-left '>
                  <p className='text-sm font-bold text-text'>
                    {user?.fullName}
                  </p>
                  <p className='text-xs text-text-muted truncate mt-0.5'>
                    {user?.email}
                  </p>
                </div>
                <div className='py-1 divide-y divide-border'>
                  <div className='py-1'>
                    {role !== 'SUPER_ADMIN' && (
                      <Link
                        to={ROUTES.SYSTEM.SETTINGS}
                        className='rounded-sm flex items-center gap-2.5 px-2 py-2 text-xs text-text hover:bg-bg-subtle transition-colors no-underline'
                      >
                        Tài khoản của tôi
                      </Link>
                    )}
                    <button
                      onClick={() => setIsCustomizerOpen(true)}
                      className='rounded-sm w-full text-left flex items-center gap-2.5 px-2 py-2 text-xs text-text hover:bg-bg-subtle transition-colors cursor-pointer'
                    >
                      Cấu hình giao diện
                    </button>
                  </div>
                  <div className='py-1'>
                    <button
                      onClick={handleLogout}
                      className='rounded-sm w-full text-left flex items-center gap-2.5 px-2 py-2 text-xs text-red-600 hover:bg-error-50 transition-colors cursor-pointer font-medium'
                    >
                      Đăng xuất
                    </button>
                  </div>
                </div>
              </div>
            )}
            trigger={['click']}
            placement='bottomRight'
          >
            <div className='cursor-pointer rounded-full border border-transparent transition-all hover:border-border-strong'>
              <Avatar
                src={user?.avatarUrl}
                userName={user?.fullName || ''}
                size={32}
                allowPreview={false}
              />
            </div>
          </Dropdown>
        </div>
      </div>

      {/* Theme Customizer Slider Drawer */}
      <ThemeCustomizerDrawer
        open={isCustomizerOpen}
        onClose={() => setIsCustomizerOpen(false)}
      />
    </>
  )
}
