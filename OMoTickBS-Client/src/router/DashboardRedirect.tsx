import { Navigate } from 'react-router-dom'
import { useAuth } from '@/components/domain/auth/hooks/useAuth'
import { ROUTES } from '@/constants/routes.constants'
import DashboardPage from '@/pages/dashboard/DashboardPage'

export function DashboardRedirect() {
  const { role } = useAuth()

  if (role === 'MEMBER') {
    return <Navigate to={ROUTES.MANAGE.BRAND_KYB} replace />
  }

  if (role === 'TICKET_STAFF') {
    return <Navigate to={ROUTES.MANAGE.POS} replace />
  }

  return <DashboardPage />
}
