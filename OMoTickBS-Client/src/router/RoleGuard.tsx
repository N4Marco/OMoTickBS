import { Navigate, Outlet } from 'react-router-dom'
import { useAuth } from '@/components/domain/auth/hooks/useAuth'
import { ROUTES } from '@/constants/routes.constants'
import type { UserRole } from '@/types/auth/auth.dto'

interface RoleGuardProps {
  allowedRoles: UserRole[]
}

/**
 * Route bảo vệ theo vai trò: Chỉ cho phép truy cập nếu user thuộc 1 trong các vai trò allowedRoles.
 * Nếu không, redirect về trang Forbidden.
 */
export const RoleGuard = ({ allowedRoles }: RoleGuardProps) => {
  const { role } = useAuth()

  if (!role || !allowedRoles.includes(role)) {
    return <Navigate to={ROUTES.FORBIDDEN} replace />
  }

  return <Outlet />
}
