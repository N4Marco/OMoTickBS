import { useState } from 'react'
import { Layout, Menu, Button } from 'antd'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { createPortal } from 'react-dom'
import { ChevronLeft, ChevronRight } from 'lucide-react'
import { useAuthStore, selectUser, selectUserRole } from '@/store'
import { logout as logoutApi } from '@/api/auth.api'
import { ROUTES } from '@/constants/routes.constants'
import { DashboardSidebarFooter } from './DashboardSidebarFooter'
import {
  LANGUAGE_OPTIONS,
  ROLE_LABELS,
  buildNavItems
} from './DashboardSidebar.constants'
import { DashboardSidebarLanguageModal } from './DashboardSidebarLanguageModal'
import { DashboardSidebarNotificationsModal } from './DashboardSidebarNotificationsModal'
import { DashboardSidebarOptionsModal } from './DashboardSidebarOptionsModal'
import type { ThemeMode } from './DashboardSidebar.types'

const { Sider } = Layout

export function DashboardSidebar() {
  const [collapsed, setCollapsed] = useState(false)
  const [isOptionsOpen, setIsOptionsOpen] = useState(false)
  const [isLanguageModalOpen, setIsLanguageModalOpen] = useState(false)
  const [isNotificationsOpen, setIsNotificationsOpen] = useState(false)
  const [themeMode, setThemeMode] = useState<ThemeMode>('system')
  const [language, setLanguage] = useState('vi')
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
    <>
      <Sider
        className='h-screen border-r border-neutral-200! bg-white! [&>.ant-layout-sider-children]:flex [&>.ant-layout-sider-children]:h-full [&>.ant-layout-sider-children]:flex-col'
        collapsible
        collapsed={collapsed}
        trigger={null}
        width={250}
        collapsedWidth={64}
      >
        <div className='flex min-h-0 flex-1 flex-col'>
          <div className='flex h-14 items-center justify-between border-b border-neutral-200 px-4'>
            {!collapsed && (
              <Link
                to={ROUTES.HOME}
                className='text-[15px] font-bold text-blue-600 no-underline'
              >
                OMoTickBS
              </Link>
            )}
            <Button
              type='text'
              size='small'
              icon={
                collapsed ? (
                  <ChevronRight size={15} />
                ) : (
                  <ChevronLeft size={15} />
                )
              }
              onClick={() => setCollapsed(!collapsed)}
              aria-label={collapsed ? 'Expand menu' : 'Collapse menu'}
              className='ml-auto text-gray-400 hover:text-gray-700'
            />
          </div>

          {!collapsed && role && (
            <div className='flex items-center justify-center bg-blue-50 py-2'>
              <span className='px-2.5 py-0.5 text-xs font-medium'>
                {ROLE_LABELS[role]}
              </span>
            </div>
          )}

          <Menu
            mode='inline'
            selectedKeys={[selectedKey]}
            inlineCollapsed={collapsed}
            items={navItems}
            className='min-h-0 flex-1 bg-transparent!'
          />

          {!collapsed ? (
            <DashboardSidebarFooter
              fullName={user?.fullName}
              email={user?.email}
              onOpenNotifications={() => setIsNotificationsOpen(true)}
              onOpenOptions={() => setIsOptionsOpen(true)}
            />
          ) : null}
        </div>
      </Sider>

      <DashboardSidebarOptionsModal
        open={isOptionsOpen}
        themeMode={themeMode}
        language={language}
        onChangeTheme={setThemeMode}
        onOpenLanguageModal={() => setIsLanguageModalOpen(true)}
        onClose={() => {
          setIsOptionsOpen(false)
          setIsLanguageModalOpen(false)
        }}
        onLogout={handleLogout}
      />

      {isOptionsOpen &&
        createPortal(
          <DashboardSidebarLanguageModal
            open={isLanguageModalOpen}
            language={language}
            languageOptions={LANGUAGE_OPTIONS}
            onChangeLanguage={setLanguage}
            onClose={() => setIsLanguageModalOpen(false)}
          />,
          document.body
        )}

      <DashboardSidebarNotificationsModal
        open={isNotificationsOpen}
        onClose={() => setIsNotificationsOpen(false)}
      />
    </>
  )
}
