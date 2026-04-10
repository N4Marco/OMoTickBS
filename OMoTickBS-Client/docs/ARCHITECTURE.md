# OMoTickBS Client — Architecture Guide

> **Audience:** Toàn bộ dev team  
> **Maintained by:** Tech Lead  
> **Stack:** React 19 · TypeScript · Vite · Tailwind CSS v4 · Ant Design · Axios · Zod · i18next · Mapbox GL · Motion

---

## Table of Contents

1. [Folder Structure](#1-folder-structure)
2. [File Naming Conventions](#2-file-naming-conventions)
3. [Component Rules](#3-component-rules)
4. [State Management](#4-state-management)
5. [API Layer](#5-api-layer)
6. [TypeScript Conventions](#6-typescript-conventions)
7. [Styling Rules](#7-styling-rules)
8. [Routing & Constants](#8-routing--constants)
9. [i18n](#9-i18n)
10. [Form & Validation](#10-form--validation)
11. [Code Documentation Rules](#11-code-documentation-rules)
12. [Do / Don't Quick Reference](#12-do--dont-quick-reference)

---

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
| `pages/` | Route component, chỉ compose, không chứa business logic |
| `hooks/` | Hook tiện ích, không thuộc domain nào |
| `utils/` | Pure function, không có state hay side effect |
| `lib/` | Config/wrapper cho thư viện bên ngoài |
| `types/` | TypeScript types của toàn bộ dự án |
| `schemas/` | Zod schemas của toàn bộ dự án |
| `constants/` | Constants toàn dự án, bao gồm routes và error codes |

---

## 2. File Naming Conventions

### 2.1 Quy tắc chung

| Loại | Quy tắc | Ví dụ |
|---|---|---|
| React component file | `PascalCase.tsx` | `BookingCard.tsx` |
| Component folder | `PascalCase/` | `BookingCard/` |
| Hook file | `camelCase.ts` — prefix `use` | `useBooking.ts` |
| Utility file | `camelCase.utils.ts` | `date.utils.ts` |
| API file | `camelCase.api.ts` | `booking.api.ts` |
| Type file | `camelCase.types.ts` | `booking.types.ts` |
| Schema file | `camelCase.schema.ts` | `booking.schema.ts` |
| Store file | `camelCase.store.ts` | `booking.store.ts` |
| Constants file | `camelCase.constants.ts` | `routes.constants.ts` |
| Test file | `<original>.test.ts(x)` | `BookingCard.test.tsx` |
| Page component | `PascalCase` + suffix `Page` | `BookingPage.tsx` |
| Config file | `camelCase.config.ts` | `vite.config.ts` |
| Index barrel | `index.ts` | `index.ts` |

### 2.2 Quy tắc đặt tên biến / function

```ts
// ✅ Component — PascalCase
const BookingCard = () => { ... }

// ✅ Hook — camelCase, bắt đầu bằng "use"
const useBookingStatus = () => { ... }

// ✅ Event handler — camelCase, bắt đầu bằng "handle"
const handleSubmit = () => { ... }

// ✅ Boolean state/prop — bắt đầu bằng "is", "has", "can", "should"
const isLoading = true
const hasError = false
const canSubmit = true

// ✅ Async function — bắt đầu bằng "fetch", "get", "create", "update", "delete"
const fetchBookings = async () => { ... }
const createOrder = async () => { ... }

// ✅ Constants — SCREAMING_SNAKE_CASE
const MAX_SEAT_PER_ORDER = 8
const API_BASE_URL = '/api/v1'

// ✅ Zod schema — camelCase + suffix "Schema"
const bookingFormSchema = z.object({ ... })

// ✅ TypeScript type/interface — PascalCase
type BookingStatus = 'pending' | 'confirmed' | 'cancelled'
interface BookingCardProps { ... }
```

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

## 6. TypeScript Conventions

```ts
// ✅ Dùng "type" cho unions, intersections, primitives
type ID = string
type Status = 'pending' | 'confirmed' | 'cancelled'
type BookingWithUser = Booking & { user: User }

// ✅ Dùng "interface" cho object shapes / props
interface Booking {
  id: string
  status: Status
  createdAt: Date
}

// ✅ Generic API response wrapper
interface ApiResponse<T> {
  data: T
  message: string
  success: boolean
}

interface PaginatedResponse<T> extends ApiResponse<T[]> {
  total: number
  page: number
  pageSize: number
}

// ✅ Không dùng "any" — dùng "unknown" khi không biết type
const handleError = (error: unknown) => { ... }

// ✅ Dùng "satisfies" operator để validate without widening
const theme = {
  primary: '#3b82f6',
  secondary: '#64748b',
} satisfies Record<string, string>

// ✅ Enum — chỉ dùng string enum, không dùng numeric
enum BookingStatus {
  Pending = 'pending',
  Confirmed = 'confirmed',
  Cancelled = 'cancelled',
}

// ✅ Path aliases — luôn dùng @ alias thay vì relative hell
import { useAuthStore } from '@/store/auth.store'  // ✅
import { useAuthStore } from '../../../../auth'     // ❌
```

---

## 7. Styling Rules

### 7.1 Ưu tiên

```
1. Tailwind utility classes       → hầu hết mọi thứ
2. CSS custom properties (@theme) → design tokens / theme colors
3. CSS Modules (.module.css)      → animations phức tạp, nếu cần
4. Antd theme config              → chỉ cho Ant Design components
```

### 7.2 Class ordering (dùng Prettier plugin)

```
1. Layout        (flex, grid, block)
2. Position      (relative, absolute, top-*, z-*)
3. Size          (w-*, h-*, min-*, max-*)
4. Spacing       (p-*, m-*, gap-*)
5. Typography    (text-*, font-*, leading-*)
6. Color         (bg-*, text-*, border-*)
7. Effects       (shadow-*, opacity-*, blur-*)
8. Transition    (transition, duration-*, ease-*)
9. Interactive   (hover:, focus:, active:)
10. Responsive   (sm:, md:, lg:, xl:)
11. Dark mode    (dark:)
```

### 7.3 Dynamic classes

```tsx
// ✅ Dùng clsx / cn (không template literal)
import { clsx } from 'clsx'

const cn = (...inputs: ClassValue[]) => clsx(inputs)

<div className={cn(
  'flex items-center rounded-lg px-4 py-2',
  isActive && 'bg-primary-500 text-white',
  disabled && 'opacity-50 cursor-not-allowed',
  className
)} />

// ❌ Tránh
<div className={`flex ${isActive ? 'bg-blue-500' : ''}`} />
```

---

## 8. Routing & Constants

### 8.1 Routes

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

## 10. Form & Validation

```ts
// ✅ Zod schema định nghĩa tập trung trong src/schemas/
// schemas/booking.schema.ts
import { z } from 'zod'

export const createBookingSchema = z.object({
  eventId: z.string().uuid(),
  seatIds: z.array(z.string()).min(1).max(8),
  paymentMethod: z.enum(['card', 'momo', 'zalopay']),
})

export type CreateBookingInput = z.infer<typeof createBookingSchema>

// ✅ Kết hợp với React Hook Form
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'

const form = useForm<CreateBookingInput>({
  resolver: zodResolver(createBookingSchema),
  defaultValues: { seatIds: [], paymentMethod: 'card' },
})
```

---

## 11. Code Documentation Rules

Waterfall yêu cầu tài liệu hoá rõ ràng **trước và trong khi code**. Mọi hàm phức tạp, interface quan trọng, và component props phải có JSDoc.

### 11.1 Quy tắc bắt buộc JSDoc

| Loại | Bắt buộc JSDoc? |
|---|---|
| API functions (trong `src/api/`) | ✅ Bắt buộc |
| Store actions phức tạp | ✅ Bắt buộc |
| Utility functions (`src/utils/`) | ✅ Bắt buộc |
| Custom hooks | ✅ Bắt buộc |
| TypeScript interfaces / types | ✅ Bắt buộc (mô tả mục đích) |
| Component props interface | ✅ Bắt buộc (mô tả từng prop) |
| UI primitive components | Khuyến khích |
| Event handlers đơn giản | Không cần |

### 11.2 Ví dụ chuẩn

```ts
/**
 * Lấy danh sách vé đã đặt của người dùng.
 * @param {BookingFilters} filters - Các tiêu chí lọc (ngày, trạng thái).
 * @returns {Promise<PaginatedResponse<Booking>>} Danh sách vé có phân trang.
 */
export const getBookings = (filters: BookingFilters): Promise<PaginatedResponse<Booking>> => {
  return bookingApi.getAll(filters).then((r) => r.data)
}

/**
 * Props của BookingCard component.
 */
interface BookingCardProps {
  /** ID duy nhất của booking. */
  id: string
  /** Tên sự kiện được đặt. */
  title: string
  /** Ngày diễn ra sự kiện. */
  date: Date
  /** Trạng thái hiện tại của booking. */
  status: BookingStatus
  /** Callback khi người dùng huỷ đặt vé. */
  onCancel?: (id: string) => void
}

/**
 * Định dạng ngày tháng theo locale Việt Nam.
 * @param {Date} date - Đối tượng Date cần định dạng.
 * @param {string} [format='dd/MM/yyyy'] - Pattern định dạng (tuỳ chọn).
 * @returns {string} Chuỗi ngày tháng đã định dạng.
 */
export const formatDate = (date: Date, format = 'dd/MM/yyyy'): string => {
  // ...
}
```

---

## 12. Do / Don't Quick Reference

### ✅ DO

- Đặt code đúng layer (api / store / components / utils)
- Gom toàn bộ API calls vào `src/api/` để dễ review contract với Backend
- Gom toàn bộ stores vào `src/store/` và tài liệu hoá quan hệ giữa stores trong `store/index.ts`
- Dùng `@/` path alias tuyệt đối
- Validate props bằng TypeScript, input bằng Zod (tại `src/schemas/`)
- Tách business logic vào custom hook, không để trong component
- Mỗi file chỉ làm 1 việc (Single Responsibility)
- Viết JSDoc cho mọi API function, utility function, custom hook, và interface quan trọng
- Map toàn bộ error codes từ Backend vào `constants/error-codes.constants.ts` trước khi code

### ❌ DON'T

- Không tạo API file riêng lẻ ngoài `src/api/` — phải tập trung để review được
- Không tạo store mới mà chưa cập nhật sơ đồ quan hệ ở `store/index.ts`
- Không đặt business logic trong `pages/`
- Không để `console.log` trong code đã merge
- Không dùng `any` — dùng `unknown` hoặc generic
- Không hard-code string text, màu sắc, URL, hay error message
- Không tạo component > 200 dòng — refactor thành sub-components
- Không call API trực tiếp trong component — đi qua custom hook

---

*Last updated: April 2026 — vui lòng cập nhật khi có thay đổi kiến trúc.*
