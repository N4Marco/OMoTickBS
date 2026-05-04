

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

## 11. Code Documentation Rules

Waterfall yêu cầu tài liệu hoá rõ ràng **trước và trong khi code**. Mọi hàm phức tạp, interface quan trọng, và component props phải có JSDoc.

### 11.1 Quy tắc bắt buộc JSDoc


#### Quy tắc ngôn ngữ JSDoc
- **Tất cả JSDoc phải viết bằng tiếng Việt, không dùng tiếng Anh.**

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
