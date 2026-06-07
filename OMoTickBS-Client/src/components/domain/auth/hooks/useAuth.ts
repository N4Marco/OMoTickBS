import { login, register, logout } from '@/api/auth.api'
import { ROUTES } from '@/constants/routes.constants'
import type { LoginFormValues, RegisterFormValues } from '@/schemas/auth.schema'
import {
  selectIsAuthenticated,
  selectUser,
  selectUserRole,
  useAuthStore
} from '@/store/auth.store'
import type { UserRole } from '@/types/auth/auth.dto'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useLocation, useNavigate } from 'react-router-dom'
import { useError } from '@/hooks/use-error'

const DASHBOARD_ROLES: UserRole[] = [
  'TICKET_STAFF',
  'CINEMA_MANAGER',
  'BRAND_ADMIN',
  'SUPER_ADMIN'
]

function resolveRedirect(role: UserRole, from: string): string {
  const isDefaultFrom = from === ROUTES.HOME

  if (isDefaultFrom && role === 'TICKET_STAFF') {
    return ROUTES.MANAGE.POS
  }

  if (isDefaultFrom && DASHBOARD_ROLES.includes(role)) {
    return ROUTES.MANAGE.ROOT
  }

  return from
}

export function useAuth() {
  const setAuth = useAuthStore((s) => s.setAuth)
  const logoutStore = useAuthStore((s) => s.logout)
  const user = useAuthStore(selectUser)
  const role = useAuthStore(selectUserRole)
  const isAuthenticated = useAuthStore(selectIsAuthenticated)
  const setAuthModalOpen = useAuthStore((s) => s.setAuthModalOpen)

  const navigate = useNavigate()
  const location = useLocation()
  const queryClient = useQueryClient()
  const from =
    (location.state as { from?: Location })?.from?.pathname ?? ROUTES.HOME

  const { handleError } = useError()

  const loginMutation = useMutation({
    mutationFn: login,
    onSuccess: ({ accessToken, user }) => {
      setAuth({ accessToken }, user!)
      setAuthModalOpen(false)
      navigate(resolveRedirect(user!.role, from), { replace: true })
    },
    onError: handleError
  })

  const registerMutation = useMutation({
    mutationFn: (values: RegisterFormValues) => {
      const { email, password, fullName, phoneNumber } = values
      return register({
        email,
        password,
        fullName,
        phoneNumber
      })
    },
    onSuccess: (_, variables) => {
      loginMutation.mutate({
        email: variables.email,
        password: variables.password
      })
    },
    onError: handleError
  })

  const logoutMutation = useMutation({
    mutationFn: logout,
    onSuccess: () => {
      // Clear hết các requests gửi lên còn đang chạy (Vì chạy rồi cũng bị trả 401 do đã clear hết token)
      queryClient.clear()
      logoutStore()
      navigate(ROUTES.HOME, { replace: true })
    },
    onError: handleError
  })

  const handleLogin = async (values: LoginFormValues) => {
    loginMutation.mutate(values)
  }

  const handleRegister = async (values: RegisterFormValues) => {
    registerMutation.mutate(values)
  }

  const handleLogout = async () => {
    logoutMutation.mutate()
  }

  return {
    handleLogin,
    handleRegister,
    handleLogout,
    user,
    role,
    isAuthenticated,
    isLoading:
      loginMutation.isPending ||
      registerMutation.isPending ||
      logoutMutation.isPending
  }
}
