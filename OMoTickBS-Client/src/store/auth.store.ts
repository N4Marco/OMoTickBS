import { create } from 'zustand'
import { persist } from 'zustand/middleware'
import type { User, AuthTokens } from '@/types/auth.types'

/**
 * Store quản lý trạng thái xác thực người dùng.
 */
interface AuthState {
  accessToken: string | null
  user: User | null

  setAuth: (tokens: AuthTokens, user: User) => void

  setUser: (user: User) => void

  logout: () => void
}

/**
 * Store Zustand persist lưu accessToken và user vào localStorage.
 */
export const useAuthStore = create<AuthState>()(
  persist(
    (set) => ({
      accessToken: null,
      user: null,

      setAuth: ({ accessToken }, user) => set({ accessToken, user }),

      setUser: (user) => set({ user }),

      logout: () => set({ accessToken: null, user: null })
    }),
    { name: 'auth-storage' }
  )
)

// Selector helpers
export const selectIsAuthenticated = (s: AuthState) => !!s.accessToken
export const selectUser = (s: AuthState) => s.user
export const selectUserRole = (s: AuthState) => s.user?.role
