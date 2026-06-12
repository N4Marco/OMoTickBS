import { useState, useEffect } from 'react'
import { Outlet } from 'react-router-dom'
import { ConfigProvider, theme as antdTheme } from 'antd'
import { DashboardSidebar } from './DashboardSidebar'
import DashboardHeader from './DashboardHeader'
import { useUiStore } from '@/store/ui.store'
import { AuthModal } from '@/components/domain/auth/AuthModal'
import SessionExpiredModal from '@/components/shared/SessionExpiredModal'

const densityMap = {
  compact: 'small',
  comfortable: 'middle',
  spacious: 'large'
} as const

const primaryColorHexMap = (isDark: boolean) =>
  ({
    blue: '#3b82f6',
    purple: '#a855f7',
    green: '#22c55e',
    orange: '#f97316',
    red: '#ef4444',
    default: isDark ? '#02dce7' : '#0ea5e9'
  }) as const

const themeTokenMap = {
  light: {
    colorBgBase: '#faf8ff',
    colorBgContainer: '#ffffff',
    colorBgElevated: '#ffffff',
    colorTextBase: '#131b2e',
    colorTextSecondary: '#6e7881',
    colorBorder: '#b8c8d8',
    colorBorderSecondary: '#d9e4f0'
  },
  dark: {
    colorBgBase: '#0d1220',
    colorBgContainer: '#090e1a',
    colorBgElevated: '#090e1a',
    colorTextBase: '#e8f4fd',
    colorTextSecondary: '#5a7a92',
    colorBorder: '#2e4a60',
    colorBorderSecondary: '#1c3048'
  }
} as const

const themeComponentsMap = {
  light: {
    Modal: {
      contentBg: '#ffffff',
      headerBg: 'transparent',
      footerBg: 'transparent'
    },
    Form: {
      labelColor: '#3e4850'
    },
    Card: {
      colorBgContainer: '#ffffff',
      colorBorderSecondary: '#d9e4f0'
    },
    Input: {
      colorBgContainer: '#ffffff',
      colorBorder: '#d9e4f0'
    },
    Select: {
      colorBgContainer: '#ffffff',
      colorBorder: '#d9e4f0'
    },
    DatePicker: {
      colorBgContainer: '#ffffff',
      colorBorder: '#d9e4f0'
    },
    Tooltip: {
      colorBgSpotlight: '#131b2e',
      colorTextLightSolid: '#ffffff'
    }
  },
  dark: {
    Modal: {
      contentBg: '#090e1a',
      headerBg: 'transparent',
      footerBg: 'transparent'
    },
    Form: {
      labelColor: '#94b4c8'
    },
    Card: {
      colorBgContainer: '#090e1a',
      colorBorderSecondary: '#1c3048'
    },
    Input: {
      colorBgContainer: '#090e1a',
      colorBorder: '#1c3048'
    },
    Select: {
      colorBgContainer: '#090e1a',
      colorBorder: '#1c3048'
    },
    DatePicker: {
      colorBgContainer: '#090e1a',
      colorBorder: '#1c3048'
    },
    Tooltip: {
      colorBgSpotlight: '#e8f4fd',
      colorTextLightSolid: '#090e1a'
    }
  }
} as const

/**
 * Dashboard Layout dành cho Admin và Manager.
 * Bố cục tự động điều chỉnh động theo cấu hình `layout` (vertical, horizontal, mixed).
 */
export default function DashboardLayout() {
  const [collapsed, setCollapsed] = useState(false)
  const { layout, theme, primaryColor, density, container } = useUiStore()

  const [isSystemDark, setIsSystemDark] = useState(
    () => window.matchMedia('(prefers-color-scheme: dark)').matches
  )

  useEffect(() => {
    const mediaQuery = window.matchMedia('(prefers-color-scheme: dark)')
    const handler = (e: MediaQueryListEvent) => {
      setIsSystemDark(e.matches)
    }
    mediaQuery.addEventListener('change', handler)
    return () => mediaQuery.removeEventListener('change', handler)
  }, [])

  const isDark = theme === 'dark' || (theme === 'system' && isSystemDark)

  useEffect(() => {
    if (isDark) {
      document.documentElement.classList.add('dark')
    } else {
      document.documentElement.classList.remove('dark')
    }
    return () => {
      document.documentElement.classList.remove('dark')
    }
  }, [isDark])

  const colorMap = primaryColorHexMap(isDark)
  const currentThemeTokens = isDark ? themeTokenMap.dark : themeTokenMap.light
  const currentThemeComponents = isDark
    ? themeComponentsMap.dark
    : themeComponentsMap.light

  return (
    <ConfigProvider
      componentSize={densityMap[density]}
      theme={{
        algorithm: isDark
          ? antdTheme.darkAlgorithm
          : antdTheme.defaultAlgorithm,
        token: {
          colorPrimary: colorMap[primaryColor],
          ...currentThemeTokens
        },
        components: currentThemeComponents
      }}
    >
      <div
        className={`min-h-screen w-full bg-bg grid layout-${layout} density-${density} theme-${primaryColor} ${
          isDark ? 'dark' : ''
        } ${container === 'boxed' ? 'container-boxed' : ''}`}
      >
        {/* Header Area */}
        <div className='[grid-area:header] z-50 sticky top-0'>
          <DashboardHeader sidebarCollapsed={collapsed} />
        </div>

        {/* Sidebar Area */}
        <div
          className={`[grid-area:sidebar] z-30 transition-all duration-200 overflow-visible sticky top-16 h-[calc(100vh-64px)] ${
            layout === 'horizontal' ? 'hidden' : 'block'
          }`}
        >
          <DashboardSidebar collapsed={collapsed} setCollapsed={setCollapsed} />
        </div>

        {/* Content Area */}
        <div className='[grid-area:content] bg-bg min-w-0 grid'>
          <Outlet />
        </div>

        <AuthModal />
        <SessionExpiredModal />
      </div>
    </ConfigProvider>
  )
}
