import { Navigate } from 'react-router-dom'
import { useAuthStore, selectUserRole } from '@/store'
import { ROUTES } from '@/constants/routes.constants'
import DashboardPage from '@/pages/manage/DashboardPage'

export function DashboardRedirect() {
  const role = useAuthStore(selectUserRole)

  if (role === 'MEMBER') {
    return <Navigate to={ROUTES.MANAGE.BRAND_ONBOARDING} replace />
  }

  if (role === 'TICKET_STAFF') {
    return <Navigate to={ROUTES.MANAGE.POS} replace />
  }

  return <DashboardPage />
}
