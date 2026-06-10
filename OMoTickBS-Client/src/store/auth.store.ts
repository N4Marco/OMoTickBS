import { create } from 'zustand'
import { persist } from 'zustand/middleware'
import type { UserDto } from '@/types/auth/auth.dto'

/**
 * Store quản lý trạng thái xác thực người dùng.
 */
interface AuthState {
  accessToken: string | null
  user: UserDto | null
  sessionExpired: boolean | undefined
  isAuthModalOpen: boolean
  authMode: 'login' | 'register'

  setAuth: (tokens: { accessToken: string }, user: UserDto) => void

  setUser: (user: UserDto) => void

  setSessionExpired: (sessionExpired: boolean) => void

  setAuthModalOpen: (isOpen: boolean) => void

  setAuthMode: (mode: 'login' | 'register') => void

  logout: () => void
}

/**
 * Lưu accessToken và user.
 */
export const useAuthStore = create<AuthState>()(
  persist(
    (set) => ({
      accessToken: null,
      user: null,
      sessionExpired: undefined,
      isAuthModalOpen: false,
      authMode: 'login',

      setAuth: ({ accessToken }, user) =>
        set({ accessToken, user, sessionExpired: false }),

      setUser: (user) => set({ user }),

      setSessionExpired: (sessionExpired) => set({ sessionExpired }),

      setAuthModalOpen: (isOpen) => set({ isAuthModalOpen: isOpen }),

      setAuthMode: (mode) => set({ authMode: mode }),

      logout: () =>
        set({ accessToken: null, user: null, sessionExpired: false })
    }),
    { name: 'auth-storage' }
  )
)

// Selector helpers
export const selectIsAuthenticated = (s: AuthState) => !!s.accessToken
export const selectUser = (s: AuthState): UserDto | null => s.user
export const selectUserRole = (s: AuthState) => s.user?.role
export const selectSessionExpired = (s: AuthState): boolean | undefined =>
  s.sessionExpired
export const selectIsAuthModalOpen = (s: AuthState): boolean =>
  s.isAuthModalOpen
export const selectAuthMode = (s: AuthState): 'login' | 'register' => s.authMode
