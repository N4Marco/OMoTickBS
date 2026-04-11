import { Navigate, Outlet } from 'react-router-dom'
import { useAuthStore, selectUserRole } from '@/store'
import { ROUTES } from '@/constants/routes.constants'
import type { UserRole } from '@/types/auth.types'

interface RoleGuardProps {
  allowedRoles: UserRole[]
}

/**
 * Route bảo vệ theo vai trò: Chỉ cho phép truy cập nếu user thuộc 1 trong các vai trò allowedRoles.
 * Nếu không, redirect về trang Forbidden.
 */
export const RoleGuard = ({ allowedRoles }: RoleGuardProps) => {
  const role = useAuthStore(selectUserRole)

  if (!role || !allowedRoles.includes(role)) {
    return <Navigate to={ROUTES.FORBIDDEN} replace />
  }

  return <Outlet />
}
