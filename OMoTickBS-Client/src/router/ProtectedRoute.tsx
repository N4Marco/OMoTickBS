import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuthStore, selectIsAuthenticated } from '@/store'
import { ROUTES } from '@/constants/routes.constants'

/**
 * Route bảo vệ: Chỉ cho phép truy cập nếu đã đăng nhập.
 * Nếu chưa đăng nhập sẽ redirect về trang đăng nhập, kèm theo state vị trí cũ để quay về sau khi login.
 */
export const ProtectedRoute = () => {
  const isAuthenticated = useAuthStore(selectIsAuthenticated)
  const location = useLocation()

  if (!isAuthenticated) {
    return (
      <Navigate to={ROUTES.AUTH.LOGIN} state={{ from: location }} replace />
    )
  }

  return <Outlet />
}
