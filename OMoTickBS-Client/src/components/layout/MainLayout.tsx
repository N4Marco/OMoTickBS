import { Outlet } from 'react-router-dom'
import Header from '@/components/layout/Header'

/** Layout gốc bọc tất cả trang (trừ trang auth) với Header cố định. */
export default function MainLayout() {
  return (
    <div className='flex min-h-screen flex-col'>
      <Header />
      <main className='flex-1'>
        <Outlet />
      </main>
    </div>
  )
}
