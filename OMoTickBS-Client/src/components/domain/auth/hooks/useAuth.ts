import { login, register } from '@/api/auth.api'
import { ROUTES } from '@/constants/routes.constants'
import { useError } from '@/hooks/use-error'
import type { LoginFormValues, RegisterFormValues } from '@/schemas/auth.schema'
import { useAuthStore } from '@/store'
import type { UserRole } from '@/types/auth.types'
import { useMutation } from '@tanstack/react-query'
import { useLocation, useNavigate } from 'react-router-dom'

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
  const { error: serverError, setError, clearError } = useError()
  const setAuth = useAuthStore((s) => s.setAuth)
  const navigate = useNavigate()
  const location = useLocation()
  const from =
    (location.state as { from?: Location })?.from?.pathname ?? ROUTES.HOME

  const loginMutation = useMutation({
    mutationFn: login,
    onSuccess: ({ accessToken, user }) => {
      setAuth({ accessToken }, user)
      navigate(resolveRedirect(user.role, from), { replace: true })
    },
    onError: (err) => {
      setError(err)
    }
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
    onError: (err) => {
      setError(err)
    }
  })

  const handleLogin = async (values: LoginFormValues) => {
    clearError()
    loginMutation.mutate(values)
  }

  const handleRegister = async (values: RegisterFormValues) => {
    clearError()
    registerMutation.mutate(values)
  }

  return {
    handleLogin,
    handleRegister,
    serverError,
    isLoading: loginMutation.isPending || registerMutation.isPending
  }
}
