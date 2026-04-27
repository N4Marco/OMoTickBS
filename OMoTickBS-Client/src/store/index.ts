/**
 * Root Store — Sơ đồ quan hệ giữa các Stores:
 *
 * [auth.store]  ──logout()──►  clears all user-scoped state
 *
 * Mọi thêm/sửa quan hệ giữa stores phải được cập nhật ở đây.
 */
export {
  useAuthStore,
  selectIsAuthenticated,
  selectUser,
  selectUserRole
} from './auth.store'

export { useLocationStore } from './location.store'
