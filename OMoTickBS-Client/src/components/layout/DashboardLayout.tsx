import { Layout } from 'antd'
import { Outlet } from 'react-router-dom'
import DashboardSidebar from './DashboardSidebar'

const { Content } = Layout

/**
 * Layout dashboard dành cho CINEMA_MANAGER, BRAND_ADMIN và SUPER_ADMIN.
 * Cấu trúc: Sidebar trái cố định + Content area phải render <Outlet />.
 */
export default function DashboardLayout() {
  return (
    <Layout className='min-h-screen'>
      <DashboardSidebar />
      <Layout>
        <Content className='bg-gray-50 p-6'>
          <Outlet />
        </Content>
      </Layout>
    </Layout>
  )
}
