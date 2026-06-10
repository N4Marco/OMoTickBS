import { ROUTES } from '@/constants/routes.constants'
import { useAuth } from '@/components/domain/auth/hooks/useAuth'
import { Navigate, Outlet } from 'react-router-dom'

/**
 * Route guard cho guest ở domain auth: Nếu đăng nhập rồi thì redirect về home, replace không cho quay lại.
 * Dùng để ngăn truy cập vào auth sau khi đã đăng nhập
 */
export function GuestRoute() {
  const { isAuthenticated } = useAuth()

  if (isAuthenticated) {
    return <Navigate to={ROUTES.HOME} replace />
  }

  return <Outlet />
}
