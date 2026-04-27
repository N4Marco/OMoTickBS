import { Layout } from 'antd'
import { AnimatePresence, motion } from 'motion/react'
import { Outlet, useNavigation } from 'react-router-dom'
import DashboardSidebar from './DashboardSidebar'

const { Content } = Layout

/**
 * Layout dashboard: sidebar cố định trái + content area scrollable phải.
 * Top progress bar chạy khi React Router đang tải route mới.
 */
export default function DashboardLayout() {
  const navigation = useNavigation()
  const isNavigating = navigation.state !== 'idle'

  return (
    <>
      {/* ── Top navigation progress bar ──────────────────────────────── */}
      <AnimatePresence>
        {isNavigating && (
          <motion.div
            key='nav-progress'
            className='fixed left-0 top-0 z-9999 h-0.75 bg-linear-to-r from-blue-500 to-blue-400 shadow-[0_0_8px_rgba(59,130,246,0.6)]'
            initial={{ width: '0%', opacity: 1 }}
            animate={{
              width: '80%',
              transition: { duration: 1, ease: [0.4, 0, 0.2, 1] }
            }}
            exit={{ width: '100%', opacity: 0, transition: { duration: 0.25 } }}
          />
        )}
      </AnimatePresence>

      {/* ── Shell ────────────────────────────────────────────────────── */}
      <Layout className='h-screen overflow-hidden bg-white'>
        <DashboardSidebar />

        <Layout className='flex flex-col bg-white! overflow-hidden '>
          <Content className='grid flex-1 grid-cols-[1fr_min(100%,80rem)_1fr] content-start overflow-y-auto p-6 lg:p-8'>
            <div className='col-start-2 w-full'>
              <Outlet />
            </div>
          </Content>
        </Layout>
      </Layout>
    </>
  )
}
