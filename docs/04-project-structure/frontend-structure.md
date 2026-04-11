## 1. Folder Structure

> **Triết lý kiến trúc:** Dự án áp dụng mô hình **Layer-based (Horizontal Architecture)** phù hợp với quy trình Waterfall — mọi yêu cầu, thiết kế, và triển khai được định nghĩa rõ theo từng tầng trước khi code. Điều này giúp các team chuyên môn (UI, State, Data) làm việc độc lập theo từng tầng trong giai đoạn Implementation.

```
src/
├── api/                        # (Data Layer) Toàn bộ API calls tập trung tại đây
│   ├── auth.api.ts
│   ├── booking.api.ts
│   ├── events.api.ts
│   ├── payment.api.ts
│   ├── profile.api.ts
│   └── tickets.api.ts
│
├── store/                      # (State Layer) Toàn bộ Zustand stores tập trung
│   ├── auth.store.ts
│   ├── cart.store.ts
│   ├── ui.store.ts
│   └── index.ts                # Root store: export + tài liệu hoá quan hệ giữa các store
│
├── components/                 # (Presentation Layer)
│   ├── layout/                 # Header, Footer, Sidebar, PageWrapper, ...
│   │   ├── Header/
│   │   └── Footer/
│   ├── shared/                 # Composed shared components (dùng ở nhiều nơi)
│   │   ├── PageHeader/
│   │   └── EmptyState/
│   ├── ui/                     # Primitive components (wrap Ant Design / Headless)
│   │   ├── Button/
│   │   ├── Input/
│   │   └── Modal/
│   └── domain/                 # Domain-specific components (theo nghiệp vụ)
│       ├── auth/
│       │   ├── LoginForm/
│       │   │   ├── index.tsx
│       │   │   └── LoginForm.tsx
│       │   └── RegisterForm/
│       ├── booking/
│       │   └── BookingCard/
│       ├── events/
│       └── tickets/
│
├── pages/                      # Route-level pages — chỉ compose components, không có logic
│   ├── HomePage.tsx
│   ├── BookingPage.tsx
│   ├── EventDetailPage.tsx
│   └── ...
│
├── hooks/                      # Global custom hooks (không thuộc domain nào)
│   ├── useDebounce.ts
│   ├── useLocalStorage.ts
│   └── useMediaQuery.ts
│
├── lib/                        # Wrappers / config cho third-party libraries
│   ├── axios.ts                # Axios instance + interceptors
│   ├── i18n.ts                 # i18next init
│   ├── mapbox.ts               # Mapbox config
│   └── error-handler.ts        # Xử lý lỗi tập trung (map error codes từ Backend)
│
├── utils/                      # Pure utility functions (không có side effects)
│   ├── date.utils.ts
│   ├── format.utils.ts
│   └── string.utils.ts
│
├── types/                      # Toàn bộ TypeScript types tập trung
│   ├── api.types.ts            # ApiResponse<T>, PaginatedResponse<T>, ...
│   ├── auth.types.ts
│   ├── booking.types.ts
│   ├── events.types.ts
│   └── common.types.ts
│
├── schemas/                    # Toàn bộ Zod schemas tập trung
│   ├── auth.schema.ts
│   ├── booking.schema.ts
│   └── events.schema.ts
│
├── constants/                  # App-wide constants
│   ├── routes.constants.ts
│   ├── query-keys.constants.ts
│   └── error-codes.constants.ts  # Map toàn bộ error codes từ Backend
│
├── router/                     # Routing config + Route Guards
│   ├── index.tsx               # Root router definition (createBrowserRouter)
│   ├── ProtectedRoute.tsx      # Guard: yêu cầu đăng nhập (isAuthenticated)
│   ├── RoleGuard.tsx           # Guard: yêu cầu role cụ thể (allowedRoles)
│   └── routes.config.tsx       # Khai báo toàn bộ routes + layout lồng nhau
│
├── assets/                     # Static files (images, fonts, svgs)
│   ├── images/
│   └── icons/
│
├── styles/                     # Global styles (nếu cần ngoài App.css)
│
├── App.css                     # Tailwind + theme tokens (entry point CSS)
├── App.tsx
└── main.tsx
```

### Nguyên tắc phân chia folder

| Đặt code ở đâu? | Điều kiện |
|---|---|
| `api/` | Mọi API call tới Backend — tập trung để dễ review contract |
| `store/` | Global state (auth token, cart, UI flags) — tập trung để thiết kế trước quan hệ giữa stores |
| `components/domain/` | Component gắn với một domain cụ thể |
| `components/ui/` | UI primitive, wrap thư viện, dùng ở bất kỳ đâu |
| `components/shared/` | Composed component, dùng ở ≥2 domain |
| `components/layout/` | Header, Footer, layout wrappers |
| `router/` | Router config, `ProtectedRoute`, `RoleGuard` — tập trung kiểm soát access |
| `pages/` | Route component, chỉ compose, không chứa business logic |
| `hooks/` | Hook tiện ích, không thuộc domain nào |
| `utils/` | Pure function, không có state hay side effect |
| `lib/` | Config/wrapper cho thư viện bên ngoài |
| `types/` | TypeScript types của toàn bộ dự án |
| `schemas/` | Zod schemas của toàn bộ dự án |
| `constants/` | Constants toàn dự án, bao gồm routes và error codes |

---


## 3. Component Rules

### 3.1 Phân loại component

```
┌─────────────────────────────────────────────────────────────────┐
│  Pages          Route-level. Chỉ compose, không có logic.        │
│  ──────────────────────────────────────────────────────────────  │
│  Domain         Gắn với nghiệp vụ. Có thể access store / API.    │
│  Components     (components/domain/)                             │
│  ──────────────────────────────────────────────────────────────  │
│  Shared         Dùng ở nhiều domain. Nhận props, không có         │
│  Components     side effect trực tiếp.                           │
│  ──────────────────────────────────────────────────────────────  │
│  Layout         Header, Footer, wrappers layout toàn trang.       │
│  Components                                                       │
│  ──────────────────────────────────────────────────────────────  │
│  UI Primitives  Wrap thư viện. Không có business logic.           │
└─────────────────────────────────────────────────────────────────┘
```

### 3.2 Cấu trúc component folder

Mọi component có nhiều hơn 1 file **phải** đặt trong folder riêng:

```
BookingCard/
├── index.ts            # Re-export: export { BookingCard } from './BookingCard'
├── BookingCard.tsx     # Component chính
├── BookingCard.types.ts  # Props interface (nếu phức tạp)
└── BookingCard.test.tsx  # Unit test
```

Component đơn giản (chỉ 1 file) — đặt thẳng, không cần folder:
```
components/ui/
└── Divider.tsx
```

### 3.3 Cấu trúc bên trong file component

```tsx
// 1. Imports — thứ tự: react → thư viện → internal absolute → relative
import { useState } from 'react'
import { Button } from 'antd'
import { useBookingStore } from '@/store/booking.store'
import { formatDate } from '@/utils/date.utils'
import type { BookingCardProps } from './BookingCard.types'

// 2. Types / Interfaces (nếu đơn giản, không cần file riêng)
interface Props extends BookingCardProps {
  className?: string
}

// 3. Sub-components / helpers (nếu nhỏ, chỉ dùng nội bộ)
const StatusBadge = ({ status }: { status: string }) => (
  <span className="...">{status}</span>
)

// 4. Component chính — named export
export const BookingCard = ({ id, title, date, status, className }: Props) => {
  // 4a. Hooks (luôn đặt trên cùng)
  const { cancelBooking } = useBookingStore()
  const [isExpanded, setIsExpanded] = useState(false)

  // 4b. Derived state / memoized values
  const formattedDate = formatDate(date)

  // 4c. Event handlers
  const handleCancel = async () => {
    await cancelBooking(id)
  }

  // 4d. Early returns (loading, error, empty)
  if (!id) return null

  // 4e. Render
  return (
    <div className={cn('...', className)}>
      ...
    </div>
  )
}
```

### 3.4 Props

```ts
// ✅ Dùng interface cho props (không dùng type alias)
interface BookingCardProps {
  id: string
  title: string
  date: Date
  onCancel?: (id: string) => void   // optional callback — prefix "on"
}

// ✅ Khai báo children tường minh
interface LayoutProps {
  children: React.ReactNode
}

// ❌ Không spread toàn bộ HTML attributes trừ khi cần
interface BadProps extends React.HTMLAttributes<HTMLDivElement> { }  // Tránh

// ✅ Forward ref đúng cách
const Input = React.forwardRef<HTMLInputElement, InputProps>((props, ref) => {
  return <input ref={ref} {...props} />
})
Input.displayName = 'Input'
```

### 3.5 Barrel exports (index.ts)

```ts
// features/booking/index.ts — chỉ export public API của feature
export { BookingCard } from './components/BookingCard'
export { BookingForm } from './components/BookingForm'
export { useBooking } from './hooks/useBooking'
export type { Booking, BookingStatus } from './types/booking.types'
// Không export: store internals, API functions, schemas
```

---

## 4. State Management

### 4.1 Nguyên tắc phân tầng state

```
Server state   → React Query (TanStack Query)   [async, cached, synced]
Global UI      → Zustand store                  [theme, auth token, cart]
Local UI       → useState / useReducer          [form input, toggle, modal open]
URL state      → useSearchParams / router       [filters, pagination, tab]
```

### 4.2 Zustand store (tập trung tại src/store/)

Tất cả Zustand stores được đặt trong `src/store/` để có cái nhìn toàn cảnh về luồng dữ liệu toàn ứng dụng, phù hợp với giai đoạn Design trong Waterfall.

```ts
// store/auth.store.ts
import { create } from 'zustand'
import { persist } from 'zustand/middleware'
import type { User } from '@/types/auth.types'

interface AuthState {
  token: string | null
  user: User | null
  setToken: (token: string) => void
  setUser: (user: User) => void
  logout: () => void
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set) => ({
      token: null,
      user: null,
      setToken: (token) => set({ token }),
      setUser: (user) => set({ user }),
      logout: () => set({ token: null, user: null }),
    }),
    { name: 'auth-storage' }
  )
)
```

### 4.3 Root Store — Tài liệu hoá quan hệ giữa các Store

> **Bắt buộc (Waterfall requirement):** File `store/index.ts` phải export tất cả stores và chứa comment tài liệu hoá rõ ràng sự tương tác giữa các stores. Quan hệ phụ thuộc chéo **phải được thiết kế và phê duyệt trước khi code** trong giai đoạn System Design.

```ts
// store/index.ts — Root Store Index
/**
 * Root Store — Sơ đồ quan hệ giữa các Stores:
 *
 * [auth.store]  ──logout()──►  [cart.store].clearCart()
 *                            ──logout()──►  [ui.store].reset()
 *
 * [cart.store]  ──checkout──►  đọc [auth.store].token để gửi request
 *
 * Mọi thay đổi về quan hệ này phải được cập nhật ở đây
 * và qua review của Tech Lead.
 */
export { useAuthStore } from './auth.store'
export { useCartStore } from './cart.store'
export { useUIStore } from './ui.store'
```

### 4.4 Query keys

```ts
// constants/query-keys.constants.ts
export const QUERY_KEYS = {
  bookings: {
    all: ['bookings'] as const,
    lists: () => [...QUERY_KEYS.bookings.all, 'list'] as const,
    list: (filters: BookingFilters) => [...QUERY_KEYS.bookings.lists(), filters] as const,
    detail: (id: string) => [...QUERY_KEYS.bookings.all, 'detail', id] as const,
  },
  events: {
    all: ['events'] as const,
    detail: (id: string) => ['events', 'detail', id] as const,
  },
} as const
```

---

## 5. API Layer

### 5.1 Axios instance

```
lib/axios.ts   → Base instance + interceptors (auth header, error handling)
api/           → Toàn bộ API functions tập trung (một file per domain)
```

Toàn bộ API contract được **định nghĩa và review tập trung** trong `src/api/`, giúp giai đoạn System Design của Waterfall dễ dàng kiểm soát và chốt cứng API endpoint trước khi triển khai.

```ts
// lib/axios.ts
import axios from 'axios'
import { useAuthStore } from '@/store/auth.store'

export const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  timeout: 10_000,
  headers: { 'Content-Type': 'application/json' },
})

apiClient.interceptors.request.use((config) => {
  const token = useAuthStore.getState().token
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

apiClient.interceptors.response.use(
  (res) => res,
  (error) => {
    if (error.response?.status === 401) {
      useAuthStore.getState().logout()
    }
    return Promise.reject(error)
  }
)
```

### 5.2 API files (tập trung tại src/api/)

```ts
// api/booking.api.ts
import { apiClient } from '@/lib/axios'
import type { Booking, CreateBookingDto, BookingFilters } from '@/types/booking.types'
import type { PaginatedResponse } from '@/types/api.types'

/**
 * API cho tính năng đặt vé.
 */
export const bookingApi = {
  getAll: (params?: BookingFilters) =>
    apiClient.get<PaginatedResponse<Booking>>('/bookings', { params }),

  getById: (id: string) =>
    apiClient.get<Booking>(`/bookings/${id}`),

  create: (dto: CreateBookingDto) =>
    apiClient.post<Booking>('/bookings', dto),

  cancel: (id: string) =>
    apiClient.patch<Booking>(`/bookings/${id}/cancel`),
}
```

### 5.3 Custom hooks bọc React Query

```ts
// hooks/useBookings.ts
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { QUERY_KEYS } from '@/constants/query-keys.constants'
import { bookingApi } from '@/api/booking.api'
import type { BookingFilters } from '@/types/booking.types'

export const useBookings = (filters?: BookingFilters) => {
  return useQuery({
    queryKey: QUERY_KEYS.bookings.list(filters ?? {}),
    queryFn: () => bookingApi.getAll(filters).then((r) => r.data),
  })
}

export const useCancelBooking = () => {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: (id: string) => bookingApi.cancel(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.bookings.all })
    },
  })
}
```

---


## 8. Routing & Constants

### 8.1 Route Guards

Hệ thống có 2 lớp guard lồng nhau:

```
App
└── ProtectedRoute          ← Lớp 1: kiểm tra isAuthenticated (có token không?)
    └── RoleGuard             ← Lớp 2: kiểm tra role có nằm trong allowedRoles không?
        └── <Page />
```

**`ProtectedRoute.tsx`** — chặn user chưa đăng nhập:

```tsx
// router/ProtectedRoute.tsx
import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuthStore } from '@/store/auth.store'
import { ROUTES } from '@/constants/routes.constants'

export const ProtectedRoute = () => {
  const token = useAuthStore((s) => s.token)
  const location = useLocation()

  if (!token) {
    // Lưu lại URL hiện tại để redirect về sau khi login
    return <Navigate to={ROUTES.AUTH.LOGIN} state={{ from: location }} replace />
  }

  return <Outlet />
}
```

**`RoleGuard.tsx`** — chặn user không đủ role:

```tsx
// router/RoleGuard.tsx
import { Navigate, Outlet } from 'react-router-dom'
import { useAuthStore } from '@/store/auth.store'
import { ROUTES } from '@/constants/routes.constants'
import type { UserRole } from '@/types/auth.types'

interface RoleGuardProps {
  allowedRoles: UserRole[]
}

export const RoleGuard = ({ allowedRoles }: RoleGuardProps) => {
  const user = useAuthStore((s) => s.user)

  if (!user || !allowedRoles.includes(user.role)) {
    return <Navigate to={ROUTES.FORBIDDEN} replace />
  }

  return <Outlet />
}
```

**`routes.config.tsx`** — khai báo toàn bộ routes với guard lồng nhau:

```tsx
// router/routes.config.tsx
import { createBrowserRouter } from 'react-router-dom'
import { ProtectedRoute } from './ProtectedRoute'
import { RoleGuard } from './RoleGuard'
import { ROUTES } from '@/constants/routes.constants'

export const router = createBrowserRouter([
  // ── Public routes (không cần auth) ──────────────────────
  { path: ROUTES.HOME,              element: <HomePage /> },
  { path: ROUTES.AUTH.LOGIN,        element: <LoginPage /> },
  { path: ROUTES.AUTH.REGISTER,     element: <RegisterPage /> },
  { path: ROUTES.MOVIES.LIST,       element: <MovieListPage /> },
  { path: ROUTES.MOVIES.DETAIL(),   element: <MovieDetailPage /> },

  // ── Protected routes (cần đăng nhập) ────────────────────
  {
    element: <ProtectedRoute />,
    children: [
      // Member routes
      { path: ROUTES.BOOKING.NEW(),          element: <BookingPage /> },
      { path: ROUTES.BOOKING.CONFIRMATION(), element: <BookingConfirmPage /> },
      { path: ROUTES.PROFILE,                element: <ProfilePage /> },
      { path: ROUTES.TICKETS,                element: <MyTicketsPage /> },
      { path: ROUTES.LOYALTY,                element: <LoyaltyPage /> },

      // Cinema Manager routes
      {
        element: <RoleGuard allowedRoles={['CINEMA_MANAGER', 'BRAND_ADMIN', 'SUPER_ADMIN']} />,
        children: [
          { path: ROUTES.MANAGE.SCREENINGS, element: <ScreeningManagePage /> },
          { path: ROUTES.MANAGE.ROOMS,      element: <RoomManagePage /> },
          { path: ROUTES.MANAGE.EVENTS,     element: <EventManagePage /> },
        ],
      },

      // Brand Admin routes
      {
        element: <RoleGuard allowedRoles={['BRAND_ADMIN', 'SUPER_ADMIN']} />,
        children: [
          { path: ROUTES.MANAGE.CINEMAS, element: <CinemaManagePage /> },
          { path: ROUTES.MANAGE.MOVIES,  element: <MovieDistributePage /> },
          { path: ROUTES.MANAGE.KYB,     element: <KybSubmitPage /> },
        ],
      },

      // Super Admin routes
      {
        element: <RoleGuard allowedRoles={['SUPER_ADMIN']} />,
        children: [
          { path: ROUTES.ADMIN.MOVIES,  element: <AdminMoviePage /> },
          { path: ROUTES.ADMIN.KYB,     element: <AdminKybPage /> },
          { path: ROUTES.ADMIN.BRANDS,  element: <AdminBrandPage /> },
        ],
      },
    ],
  },

  // ── Fallback ─────────────────────────────────────────────
  { path: ROUTES.FORBIDDEN, element: <ForbiddenPage /> },
  { path: '*',               element: <NotFoundPage /> },
])
```

**`UserRole` type** — phải sync với Backend roles:

```ts
// types/auth.types.ts
export type UserRole =
  | 'GUEST'
  | 'MEMBER'
  | 'CINEMA_MANAGER'
  | 'BRAND_ADMIN'
  | 'SUPER_ADMIN'
```

> **Quy tắc:** Không đặt logic guard trực tiếp trong `<Page />`. Mọi access control đi qua `ProtectedRoute` và `RoleGuard` trong `router/routes.config.tsx`.

---

### 8.2 Routes Constants

```ts
// constants/routes.constants.ts
export const ROUTES = {
  HOME: '/',
  AUTH: {
    LOGIN: '/auth/login',
    REGISTER: '/auth/register',
  },
  EVENTS: {
    LIST: '/events',
    DETAIL: (id: string) => `/events/${id}`,
  },
  BOOKING: {
    NEW: (eventId: string) => `/booking/new/${eventId}`,
    CONFIRMATION: (bookingId: string) => `/booking/${bookingId}/confirmation`,
  },
  PROFILE: '/profile',
  TICKETS: '/my-tickets',
} as const

// ✅ Điều hướng dùng constants, không hard-code string
navigate(ROUTES.EVENTS.DETAIL(id))
```

### 8.2 Error Codes

Trong Waterfall, toàn bộ bảng mã lỗi từ Backend phải được map và phê duyệt **trước khi code** ở giai đoạn System Design.

```ts
// constants/error-codes.constants.ts
export const ERROR_CODES = {
  // Auth errors
  AUTH_INVALID_CREDENTIALS: 'AUTH_001',
  AUTH_TOKEN_EXPIRED: 'AUTH_002',
  AUTH_FORBIDDEN: 'AUTH_003',
  // Booking errors
  BOOKING_SEAT_UNAVAILABLE: 'BOOKING_001',
  BOOKING_EVENT_FULL: 'BOOKING_002',
  BOOKING_PAYMENT_FAILED: 'BOOKING_003',
  // Common errors
  VALIDATION_ERROR: 'COMMON_001',
  NOT_FOUND: 'COMMON_002',
  SERVER_ERROR: 'COMMON_500',
} as const

export type ErrorCode = typeof ERROR_CODES[keyof typeof ERROR_CODES]
```

### 8.3 Error Handler (lib/)

```ts
// lib/error-handler.ts
import { ERROR_CODES, type ErrorCode } from '@/constants/error-codes.constants'

const ERROR_MESSAGES: Record<ErrorCode, string> = {
  [ERROR_CODES.AUTH_INVALID_CREDENTIALS]: 'Sai tên đăng nhập hoặc mật khẩu.',
  [ERROR_CODES.AUTH_TOKEN_EXPIRED]: 'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.',
  [ERROR_CODES.BOOKING_SEAT_UNAVAILABLE]: 'Ghế đã được đặt. Vui lòng chọn ghế khác.',
  // ... map toàn bộ error codes
}

/**
 * Lấy thông báo lỗi thân thiện dựa trên error code từ Backend.
 * @param {ErrorCode} code - Mã lỗi trả về từ API response.
 * @returns {string} Chuỗi thông báo lỗi hiển thị cho người dùng.
 */
export const getErrorMessage = (code: ErrorCode): string => {
  return ERROR_MESSAGES[code] ?? 'Đã xảy ra lỗi. Vui lòng thử lại.'
}
```

---

## 9. i18n

```
src/
└── locales/
    ├── en/
    │   ├── common.json       # Shared: buttons, labels, errors
    │   ├── auth.json
    │   ├── booking.json
    │   └── events.json
    └── vi/
        ├── common.json
        ├── auth.json
        ├── booking.json
        └── events.json
```

```tsx
// ✅ Dùng namespace để tránh conflict
const { t } = useTranslation('booking')
t('booking:form.seatLabel')

// ✅ Key format: camelCase, phân cấp bằng dấu chấm
{
  "form": {
    "seatLabel": "Chọn ghế",
    "submitButton": "Đặt vé"
  },
  "status": {
    "pending": "Đang chờ",
    "confirmed": "Đã xác nhận"
  }
}

// ❌ Không hard-code text tiếng Việt trong JSX
<Button>Đặt vé</Button>         // ❌
<Button>{t('form.submitButton')}</Button>  // ✅
```

---