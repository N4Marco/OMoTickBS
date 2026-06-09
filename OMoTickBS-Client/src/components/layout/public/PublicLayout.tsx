import { Outlet, useLocation } from 'react-router-dom'
import { ConfigProvider, theme as antdTheme } from 'antd'
import type { CSSProperties } from 'react'
import Header from './Header'
import Footer from './Footer'
import { ROUTES } from '@/constants/routes.constants'
import { AuthModal } from '@/components/domain/auth/AuthModal'
import SessionExpiredModal from '@/components/shared/SessionExpiredModal'

/** Glacier Glassmorphism theme tokens cho giao diện khách hàng. */
const lightThemeVars = {
  '--bg': '#faf8ff',
  '--bg-subtle': '#f0f9ff',
  '--surface': 'rgba(255, 255, 255, 0.85)',
  '--text': '#131b2e',
  '--text-muted': '#3e4850',
  '--text-subtle': '#6e7881',
  '--text-inverse': '#ffffff',
  '--border': '#d9e4f0',
  '--border-strong': '#b8c8d8',
  '--brand': '#0ea5e9',
  '--brand-hover': '#006591',
  '--brand-subtle': '#e0f2fe',
  '--tertiary': '#7c3aed',
  '--tertiary-subtle': '#ebd9fc',
  '--font-display': '"Hanken Grotesk", sans-serif',
  '--font-sans': '"Inter", sans-serif',
  '--font-mono': '"JetBrains Mono", monospace'
} as CSSProperties

/** Layout dành cho Customer, chỉ có lightmode */
export default function PublicLayout() {
  const { pathname } = useLocation()

  return (
    <ConfigProvider
      theme={{
        algorithm: antdTheme.defaultAlgorithm,
        token: {
          colorPrimary: '#0ea5e9',
          colorBgBase: '#faf8ff',
          colorBgContainer: '#ffffff',
          colorBgElevated: '#ffffff',
          colorTextBase: '#131b2e',
          colorTextSecondary: '#6e7881',
          colorBorder: '#b8c8d8',
          colorBorderSecondary: '#d9e4f0',
          borderRadius: 8,
          fontFamily: "'Inter', ui-sans-serif, system-ui, sans-serif"
        },
        components: {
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
        }
      }}
    >
      <div
        style={lightThemeVars}
        className='flex min-h-screen flex-col bg-bg text-text'
      >
        <Header />
        <main className='w-full flex-1'>
          <Outlet />
        </main>
        {pathname === ROUTES.HOME && <Footer />}

        <AuthModal />
        <SessionExpiredModal />
      </div>
    </ConfigProvider>
  )
}
