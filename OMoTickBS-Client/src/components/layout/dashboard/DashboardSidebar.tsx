import { useState } from 'react'
import { Layout, Tooltip } from 'antd'
import { Link, useLocation } from 'react-router-dom'
import {
  ChevronLeft,
  ChevronRight,
  LayoutDashboard,
  BarChart2,
  Store,
  Handshake,
  Rocket,
  LineChart,
  Building2,
  Clapperboard,
  Mail,
  MessageSquare,
  Folder,
  Kanban,
  Calendar,
  User,
  Bell,
  Settings,
  HelpCircle,
  Book,
  ChevronDown,
  ChevronUp,
  Users,
  FileText
} from 'lucide-react'
import { useAuth } from '@/components/domain/auth/hooks/useAuth'
import { ROUTES } from '@/constants/routes.constants'
import { Avatar } from '@/components/ui/Avatar'

const { Sider } = Layout

type MenuItemType = {
  label: string
  icon: React.ElementType
  badge?: string
  path: string
}

type MenuSectionType = {
  title: string
  items: MenuItemType[]
}

const getSidebarSections = (role: string): MenuSectionType[] => {
  const sections: MenuSectionType[] = []

  const overviewItems: MenuItemType[] = [
    {
      label: 'Bảng điều khiển',
      icon: LayoutDashboard,
      path: ROUTES.MANAGE.ROOT
    },
    { label: 'Thống kê', icon: BarChart2, path: ROUTES.DASHBOARD.ANALYTICS }
  ]
  if (role === 'SUPER_ADMIN' || role === 'BRAND_ADMIN') {
    overviewItems.push({
      label: 'Thương mại',
      icon: Store,
      path: ROUTES.DASHBOARD.ECOMMERCE
    })
  }
  if (role === 'SUPER_ADMIN') {
    overviewItems.push(
      { label: 'CRM', icon: Handshake, path: ROUTES.DASHBOARD.CRM },
      { label: 'SaaS', icon: Rocket, path: ROUTES.DASHBOARD.SAAS }
    )
  }
  overviewItems.push({
    label: 'Biểu đồ',
    icon: LineChart,
    path: ROUTES.DASHBOARD.CHARTS
  })
  sections.push({ title: 'TỔNG QUAN', items: overviewItems })

  let approvalTitle = 'XÉT DUYỆT'
  if (role === 'SUPER_ADMIN') {
    approvalTitle = 'PHÊ DUYỆT'
  } else if (role === 'CINEMA_MANAGER') {
    approvalTitle = 'KINH DOANH'
  }

  const approvalItems: MenuItemType[] = []
  if (role === 'SUPER_ADMIN') {
    approvalItems.push(
      {
        label: 'Duyệt KYB thương hiệu',
        icon: Building2,
        path: ROUTES.ADMIN.BRANDS
      },
      {
        label: 'Duyệt KYB rạp chiếu',
        icon: Clapperboard,
        path: ROUTES.ADMIN.KYB
      }
    )
  }
  if (role === 'BRAND_ADMIN') {
    approvalItems.push({
      label: 'Đăng ký KYB rạp chiếu',
      icon: Clapperboard,
      path: ROUTES.MANAGE.KYB
    })
  }
  approvalItems.push(
    { label: 'Khách hàng', icon: Users, path: ROUTES.COMMERCE.CUSTOMERS },
    { label: 'Hóa đơn', icon: FileText, path: ROUTES.COMMERCE.INVOICES }
  )
  sections.push({ title: approvalTitle, items: approvalItems })

  sections.push({
    title: 'ỨNG DỤNG',
    items: [
      { label: 'Hộp thư', icon: Mail, path: ROUTES.APPS.MAIL },
      { label: 'Nhắn tin', icon: MessageSquare, path: ROUTES.APPS.CHAT },
      { label: 'Tập tin', icon: Folder, path: ROUTES.APPS.FILES },
      { label: 'Kanban', icon: Kanban, path: ROUTES.APPS.KANBAN },
      { label: 'Lịch', icon: Calendar, path: ROUTES.APPS.CALENDAR }
    ]
  })

  const systemItems: MenuItemType[] = []
  if (role !== 'CINEMA_MANAGER') {
    systemItems.push({
      label: 'Người dùng',
      icon: User,
      path: ROUTES.SYSTEM.USER
    })
  }
  systemItems.push(
    { label: 'Thông báo', icon: Bell, path: ROUTES.SYSTEM.NOTIFICATION },
    { label: 'Cài đặt', icon: Settings, path: ROUTES.SYSTEM.SETTINGS },
    { label: 'Trợ giúp & Hỗ trợ', icon: HelpCircle, path: ROUTES.SYSTEM.HELP },
    { label: 'Documentation', icon: Book, path: ROUTES.SYSTEM.DOCUMENTATION }
  )
  sections.push({ title: 'HỆ THỐNG', items: systemItems })

  return sections
}

function SidebarSection({
  section,
  collapsed,
  className = ''
}: {
  section: MenuSectionType
  collapsed: boolean
  className?: string
}) {
  const [isExpanded, setIsExpanded] = useState(true)
  const location = useLocation()

  return (
    <div className={className}>
      {/* Nút expand của section */}
      {!collapsed ? (
        <button
          type='button'
          className='w-full whitespace-nowrap overflow-hidden flex items-center justify-between px-6 mb-2 text-[10px] font-bold text-text-subtle uppercase tracking-wider cursor-pointer hover:text-text transition-colors font-mono'
          onClick={() => setIsExpanded(!isExpanded)}
        >
          <span>{section.title}</span>
          {isExpanded ? (
            <ChevronUp size={14} className='text-text-subtle' />
          ) : (
            <ChevronDown size={14} className='text-text-subtle' />
          )}
        </button>
      ) : (
        <div className='flex w-full items-center justify-center px-2 mb-2 min-h-3.75'>
          <div className='h-px w-full bg-border' />
        </div>
      )}

      {/* List items */}
      <div
        className={`grid transition-all duration-300 ease-in-out ${
          isExpanded || collapsed
            ? 'grid-rows-[1fr] opacity-100'
            : 'grid-rows-[0fr] opacity-0'
        }`}
      >
        <div className='overflow-hidden'>
          <ul className='space-y-1 px-3 m-0 list-none'>
            {section.items.map((item) => {
              const Icon = item.icon
              const isActive = location.pathname === item.path

              const linkNode = (
                <Link
                  to={item.path}
                  className={`flex items-center min-w-0 ${
                    collapsed ? 'justify-center' : 'gap-3'
                  } px-2 py-1.5 rounded-sm font-display text-[13px] border transition-colors ${
                    isActive
                      ? 'bg-brand-subtle! text-brand! border-brand/20! font-bold shadow-xs'
                      : 'text-text! border-transparent hover:text-brand! font-medium'
                  }`}
                >
                  <Icon
                    size={20}
                    className={`shrink-0 ${
                      isActive ? 'text-brand!' : 'text-text-muted!'
                    }`}
                    strokeWidth={isActive ? 2.5 : 2}
                  />
                  {!collapsed && (
                    <>
                      <span className='flex-1 truncate'>{item.label}</span>
                      {item.badge && (
                        <span className=' text-text-muted! text-[11px] font-bold px-2 py-0.5 rounded-full font-mono'>
                          {item.badge}
                        </span>
                      )}
                    </>
                  )}
                </Link>
              )

              return (
                <li key={item.label}>
                  {collapsed ? (
                    <Tooltip title={item.label} placement='right'>
                      {linkNode}
                    </Tooltip>
                  ) : (
                    linkNode
                  )}
                </li>
              )
            })}
          </ul>
        </div>
      </div>
    </div>
  )
}

//#region Component
// ─── Main Sidebar Component ───────────────────────────────────────────────────
const ROLE_LABELS: Record<string, string> = {
  MEMBER: 'Thành viên',
  TICKET_STAFF: 'Nhân viên bán vé',
  CINEMA_MANAGER: 'Quản lý Rạp',
  BRAND_ADMIN: 'Quản lý Brand',
  SUPER_ADMIN: 'Super Admin'
}

interface DashboardSidebarProps {
  collapsed: boolean
  setCollapsed: (collapsed: boolean) => void
}

export function DashboardSidebar({
  collapsed,
  setCollapsed
}: DashboardSidebarProps) {
  const { user, isLoading } = useAuth()

  if (isLoading) {
    return (
      <Sider
        className='h-full border-r border-border bg-surface! [&>.ant-layout-sider-children]:flex [&>.ant-layout-sider-children]:h-full [&>.ant-layout-sider-children]:flex-col relative'
        collapsible
        collapsed={collapsed}
        trigger={null}
        width={260}
        collapsedWidth={72}
      >
        <div className='flex h-full flex-col p-4'>
          <div className='space-y-4 mt-6'>
            {[1, 2, 3, 4, 5].map((i) => (
              <div key={i} className='flex items-center gap-3'>
                <div className='h-8 w-8 rounded-sm bg-border/50 animate-pulse shrink-0'></div>
                {!collapsed && (
                  <div className='h-5 w-2/3 rounded-sm bg-border/50 animate-pulse'></div>
                )}
              </div>
            ))}
          </div>
        </div>
      </Sider>
    )
  }

  if (!user) {
    return (
      <Sider
        className='h-full border-r border-border bg-surface! [&>.ant-layout-sider-children]:flex [&>.ant-layout-sider-children]:h-full [&>.ant-layout-sider-children]:flex-col relative'
        collapsible
        collapsed={collapsed}
        trigger={null}
        width={260}
        collapsedWidth={72}
      />
    )
  }

  const sidebarSections = getSidebarSections(user.role)

  return (
    <Sider
      className='h-full border-r border-border bg-surface! [&>.ant-layout-sider-children]:flex [&>.ant-layout-sider-children]:h-full [&>.ant-layout-sider-children]:flex-col relative'
      collapsible
      collapsed={collapsed}
      trigger={null}
      width={260}
      collapsedWidth={72}
    >
      <div className='flex min-h-0 flex-1 flex-col relative'>
        {/* Nút thu gọn, mở rộng của cả left nav */}
        <button
          type='button'
          onClick={() => setCollapsed(!collapsed)}
          aria-label={collapsed ? 'Mở rộng' : 'Thu gọn'}
          className='cursor-pointer absolute top-4 -right-3 z-30 flex h-7 w-7 items-center justify-center rounded-full border border-border bg-surface shadow-sm transition-all hover:scale-105'
        >
          {collapsed ? (
            <ChevronRight size={12} className='stroke-[2.5]' />
          ) : (
            <ChevronLeft size={12} className='stroke-[2.5]' />
          )}
        </button>

        {/* Menu Items */}
        <div className='flex-1 overflow-y-auto overflow-x-hidden show-scrollbar py-6'>
          {sidebarSections.map((section, idx) => (
            <SidebarSection
              key={section.title}
              section={section}
              collapsed={collapsed}
              className={idx !== 0 ? 'mt-6' : ''}
            />
          ))}
        </div>

        {collapsed ? (
          <div className='mt-auto border-t border-border py-4 flex justify-center shrink-0'>
            <Tooltip title={user.fullName} placement='right'>
              <div className='flex cursor-pointer'>
                <Avatar
                  src={user.avatarUrl}
                  userName={user.fullName}
                  size={36}
                  allowPreview={false}
                  className='shadow-sm'
                />
              </div>
            </Tooltip>
          </div>
        ) : (
          <div className='mt-auto border-t border-border p-4 shrink-0'>
            <div className='flex items-center gap-3'>
              <Avatar
                src={user.avatarUrl}
                userName={user.fullName}
                size={36}
                allowPreview={false}
                className='shrink-0 shadow-sm'
              />
              <div className='min-w-0 flex-1'>
                <p className='truncate text-sm font-semibold leading-tight text-text'>
                  {user.fullName}
                </p>
                <p className='truncate text-xs text-text-muted mt-0.5'>
                  {ROLE_LABELS[user.role]}
                </p>
              </div>
            </div>
          </div>
        )}
      </div>
    </Sider>
  )
}
