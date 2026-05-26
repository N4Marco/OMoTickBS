# Frontend Conventions & React Clean Code — OMoTickBS Client

> React, TypeScript, Vite, Tailwind CSS, Ant Design.  
> Package root: `OMoTickBS-Client`

Tài liệu này định nghĩa các quy ước lập trình (coding conventions), nguyên tắc thiết kế components, phong cách viết CSS/Tailwind, quy cách viết tài liệu (JSDoc) và React Best Practices cho phần Frontend Client của dự án OMoTickBS.

---

## 1. File Naming Conventions

### 1.1 Quy tắc chung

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

### 1.2 Quy tắc đặt tên biến / function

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

## 2. Component Coding Conventions

### 2.1 Cấu trúc bên trong file component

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

### 2.2 Props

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

### 2.3 Logic & State của component con

- Nếu là component con thuộc nghiệp vụ (subcomponent thuộc domain), phải truyền các hàm xử lý hành động (action handlers) từ container component xuống. Các hàm này được lấy ra từ container customHook.
- Component con tự quản lý form state cục bộ (như `useForm`) và giao diện hiển thị, tránh chia nhỏ thành các customHook riêng lẻ cho từng step/subcomponent.

---

## 3. TypeScript Conventions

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
  success: boolean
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

## 4. Styling Rules

### 4.1 Ưu tiên

```
1. Tailwind utility classes       → hầu hết mọi thứ
2. CSS custom properties (@theme) → design tokens / theme colors
3. CSS Modules (.module.css)      → animations phức tạp, nếu cần
4. Antd theme config              → chỉ cho Ant Design components
```

### 4.2 Class ordering (dùng Prettier plugin)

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

### 4.3 Dynamic classes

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

## 5. Code Documentation Rules

### 5.1 Quy tắc bắt buộc JSDoc

#### Quy tắc ngôn ngữ JSDoc
- **Tất cả JSDoc phải viết bằng tiếng Việt, không dùng tiếng Anh.**
- **Quy tắc tối giản trong Component:** Chỉ viết comment/JSDoc cho các phần logic thực sự phức tạp hoặc không tường minh (ví dụ: quản lý cleanup memory, xử lý hủy tác vụ bất đồng bộ, các thuật toán đặc thù). TUYỆT ĐỐI không viết comment/JSDoc tràn lan giải thích các props, các hàm handle đơn giản, hay các cấu trúc UI cơ bản vì sẽ gây rối mắt (code clutter). Tự tài liệu hóa code bằng cách đặt tên biến, hàm rõ nghĩa và tường minh.

| Loại | Bắt buộc JSDoc? |
|---|---|
| API functions (trong `src/api/`) | ✅ Bắt buộc |
| Store actions phức tạp | ✅ Bắt buộc |
| Utility functions (`src/utils/`) | ✅ Bắt buộc |
| Custom hooks | ✅ Bắt buộc |
| TypeScript interfaces / types | ✅ Bắt buộc (mô tả mục đích) |
| Component props interface | ❌ Không cần (trừ khi cực kỳ phức tạp) |
| UI primitive components | Khuyến khích |
| Event handlers đơn giản | ❌ Không cần |

### 5.2 Ví dụ chuẩn

```ts
/**
 * Lấy danh sách vé đã đặt của người dùng.
 * 
 * @param {BookingFilters} filters - Các tiêu chí lọc (ngày, trạng thái).
 * @returns {Promise<PaginatedResponse<Booking>>} Danh sách vé có phân trang.
 */
export const getBookings = (filters: BookingFilters): Promise<PaginatedResponse<Booking>> => {
  return bookingApi.getAll(filters).then((r) => r.data)
}

/**
 * Định dạng ngày tháng theo locale Việt Nam.
 * 
 * @param {Date} date - Đối tượng Date cần định dạng.
 * @param {string} [format='dd/MM/yyyy'] - Pattern định dạng (tuỳ chọn).
 * @returns {string} Chuỗi ngày tháng đã định dạng.
 */
export const formatDate = (date: Date, format = 'dd/MM/yyyy'): string => {
  // ...
}
```

---

## 6. Do / Don't Quick Reference

### ✅ DO

- Đặt code đúng layer (api / store / components / utils)
- Gom toàn bộ API calls vào `src/api/` để dễ review contract với Backend
- Gom toàn bộ stores vào `src/store/` và tài liệu hoá quan hệ giữa stores trong `store/index.ts`
- Dùng `@/` path alias tuyệt đối
- Validate props bằng TypeScript, input bằng Zod (tại `src/schemas/`)
- Tách business logic phức tạp vào custom hook, giữ Component chỉ để render UI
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
- Không tách Component quá sớm khi chưa thực sự phải tái sử dụng (dưới 300-400 dòng vẫn bình thường)
- Không tự viết Data Fetching bằng useEffect — đi qua custom hook bọc React Query/SWR

---

## 7. React Clean Code & Best Practices

Dưới đây là 13 nguyên tắc cốt lõi khi phát triển ứng dụng React nhằm tối ưu hiệu năng, giảm độ phức tạp và tăng khả năng bảo trì codebase.

### 1. Không cần check null và undefined khi thao tác UI đó không thể xảy ra
* **Chi tiết:** Nếu một trường dữ liệu chắc chắn tồn tại nhờ các lớp bảo vệ bên ngoài (ví dụ: `RoleGuard` hoặc check null ở đầu component), tuyệt đối không dùng optional chaining (`?.`) tràn lan. Việc này làm mờ đi luồng dữ liệu thực tế và tạo ra các nhánh logic thừa.
* ❌ **Sai (x):**
  ```tsx
  // Đã được bảo vệ bởi RoleGuard (chỉ cho phép ADMIN đăng nhập và truy cập trang này)
  const AdminDashboard = () => {
    const user = useAuthStore((s) => s.user); // user ở đây chắc chắn có dữ liệu
    return (
      <div>
        <h1>Chào mừng, {user?.name ?? 'Khách'}</h1>
        <p>Email: {user?.email}</p>
      </div>
    );
  };
  ```
* ✅ **Đúng (v):**
  ```tsx
  const AdminDashboard = () => {
    const user = useAuthStore((s) => s.user)!; // Hoặc TypeScript đã tự nhận diện
    return (
      <div>
        <h1>Chào mừng, {user.name}</h1>
        <p>Email: {user.email}</p>
      </div>
    );
  };
  ```

### 2. Đừng đưa vào State những gì có thể tính toán trực tiếp (Derived State)
* **Chi tiết:** Nếu một biến có thể được tính toán từ Props hoặc State hiện tại, tuyệt đối không tạo thêm State mới và đồng bộ qua `useEffect`. Hãy tính toán trực tiếp trong mỗi lần render vì cơ chế render của React cực kỳ nhanh.
* ❌ **Sai (x):**
  ```tsx
  const ProductList = ({ items }: { items: Product[] }) => {
    const [searchKeyword, setSearchKeyword] = useState('');
    const [filteredItems, setFilteredItems] = useState<Product[]>([]);

    useEffect(() => {
      setFilteredItems(
        items.filter((item) => item.name.toLowerCase().includes(searchKeyword.toLowerCase()))
      );
    }, [items, searchKeyword]); // Tạo state phụ và useEffect dư thừa

    return <List data={filteredItems} />;
  };
  ```
* ✅ **Đúng (v):**
  ```tsx
  const ProductList = ({ items }: { items: Product[] }) => {
    const [searchKeyword, setSearchKeyword] = useState('');

    // Tính toán trực tiếp trong mỗi lần render
    const filteredItems = items.filter((item) =>
      item.name.toLowerCase().includes(searchKeyword.toLowerCase())
    );

    return <List data={filteredItems} />;
  };
  ```

### 3. useEffect dùng để đồng bộ hệ thống, KHÔNG dùng để xử lý chuỗi sự kiện
* **Chi tiết:** Tránh việc sử dụng `useEffect` để tạo ra "phản ứng dây chuyền" sau một hành động của user. Tất cả các bước trong chuỗi sự kiện nên được xử lý tập trung trong một Event Handler duy nhất.
* ❌ **Sai (x):**
  ```tsx
  const CheckoutForm = () => {
    const [isSubmitted, setIsSubmitted] = useState(false);
    const [apiSuccess, setApiSuccess] = useState(false);

    const handleSubmit = () => {
      setIsSubmitted(true);
    };

    useEffect(() => {
      if (isSubmitted) {
        bookingApi.create(formData).then(() => setApiSuccess(true));
      }
    }, [isSubmitted]);

    useEffect(() => {
      if (apiSuccess) {
        navigate(ROUTES.BOOKING.CONFIRMATION);
      }
    }, [apiSuccess]);

    return <button onClick={handleSubmit}>Đặt vé</button>;
  };
  ```
* ✅ **Đúng (v):**
  ```tsx
  const CheckoutForm = () => {
    const handleSubmit = async () => {
      try {
        await bookingApi.create(formData);
        navigate(ROUTES.BOOKING.CONFIRMATION);
      } catch (error) {
        showErrorNotification(error);
      }
    };

    return <button onClick={handleSubmit}>Đặt vé</button>;
  };
  ```

### 4. Không tách Component cho đến khi thực sự phải tái sử dụng (Tránh Over-abstraction)
* **Chi tiết:** Việc tách JSX thành file mới quá sớm bắt buộc bạn phải truyền một đống props qua lại, gây mất thời gian đọc hiểu code. JSX dưới 300-400 dòng là hoàn toàn bình thường. Nếu JSX quá rối, hãy dùng các hàm render phụ ngay trong file. Chỉ tách file mới khi đoạn code đó thực sự được dùng ở 2 nơi trở lên.
* ❌ **Sai (x):**
  ```tsx
  // Tách ra file riêng `MovieCardHeader.tsx` chỉ để hiển thị ảnh & title trong duy nhất component `MovieCard`
  // Gây loãng folder và mất công truyền props
  import { MovieCardHeader } from './MovieCardHeader';

  const MovieCard = ({ movie }) => {
    return (
      <div className="card">
        <MovieCardHeader title={movie.title} thumbnail={movie.thumbnail} />
        <div className="body">{movie.description}</div>
      </div>
    );
  };
  ```
* ✅ **Đúng (v):**
  ```tsx
  // Viết gộp trong file, hoặc tách thành hàm phụ nếu JSX quá dài
  const MovieCard = ({ movie }) => {
    const renderHeader = () => (
      <div className="header">
        <img src={movie.thumbnail} alt={movie.title} />
        <h3>{movie.title}</h3>
      </div>
    );

    return (
      <div className="card">
        {renderHeader()}
        <div className="body">{movie.description}</div>
      </div>
    );
  };
  ```

### 5. Dùng Composition thay vì nhồi nhét Global State (Redux/Zustand)
* **Chi tiết:** Khi gặp vấn đề truyền props quá sâu (prop-drilling), hãy nghĩ đến Component Composition (truyền component con qua prop `children` hoặc props khác) trước khi vội vã đưa dữ liệu lên Global Store (Zustand) hay Context API.
* ❌ **Sai (x):**
  ```tsx
  // Tạo global store chỉ để quản lý trạng thái hiển thị sidebar hoặc form của một Widget cụ thể
  const useSidebarStore = create((set) => ({
    isOpen: false,
    toggle: () => set((state) => ({ isOpen: !state.isOpen })),
  }));
  ```
* ✅ **Đúng (v):**
  ```tsx
  // Thiết kế component dạng Container nhận children để tránh truyền prop qua nhiều tầng trung gian
  const Layout = ({ sidebar, content }: { sidebar: React.ReactNode; content: React.ReactNode }) => {
    return (
      <div className="flex">
        <aside className="w-64">{sidebar}</aside>
        <main className="flex-1">{content}</main>
      </div>
    );
  };
  ```

### 6. Giao việc Data Fetching cho thư viện chuyên dụng
* **Chi tiết:** Tự viết Data Fetching bằng `useEffect` là nguồn gốc của các bug như race conditions, memory leaks và tốn thời gian xử lý loading/error state. Hãy dùng React Query (TanStack Query) hoặc SWR để quản lý và tối ưu hóa việc gọi API.
* ❌ **Sai (x):**
  ```tsx
  const EventDetail = ({ eventId }) => {
    const [data, setData] = useState<Event | null>(null);
    const [isLoading, setIsLoading] = useState(true);
    const [error, setError] = useState<Error | null>(null);

    useEffect(() => {
      let isMounted = true;
      setIsLoading(true);
      eventApi.getById(eventId)
        .then((res) => { if (isMounted) setData(res.data); })
        .catch((err) => { if (isMounted) setError(err); })
        .finally(() => { if (isMounted) setIsLoading(false); });

      return () => { isMounted = false; };
    }, [eventId]);

    if (isLoading) return <Spinner />;
    // ...
  };
  ```
* ✅ **Đúng (v):**
  ```tsx
  // Sử dụng React Query thông qua Custom Hook bọc sẵn
  const EventDetail = ({ eventId }) => {
    const { data: event, isLoading, error } = useEvent(eventId);

    if (isLoading) return <Spinner />;
    // ...
  };
  ```

### 7. Nguyên tắc "Bảo vệ sớm, Thoát sớm" (Early Return)
* **Chi tiết:** Giải quyết các trường hợp lỗi, loading hoặc rỗng ngay ở phần đầu file component. Điều này giúp luồng xử lý chính (happy path) ở phía dưới sạch sẽ, không bị lùi sâu vào các tab lồng nhau của biểu thức điều kiện.
* ❌ **Sai (x):**
  ```tsx
  const BookingStatus = ({ booking, isLoading, error }) => {
    return (
      <div>
        {isLoading ? (
          <p>Đang tải dữ liệu...</p>
        ) : error ? (
          <p>Có lỗi xảy ra!</p>
        ) : (
          booking && (
            <div className="status-box">
              <h2>Mã vé: {booking.id}</h2>
              <p>Trạng thái: {booking.status}</p>
            </div>
          )
        )}
      </div>
    );
  };
  ```
* ✅ **Đúng (v):**
  ```tsx
  const BookingStatus = ({ booking, isLoading, error }) => {
    if (isLoading) return <p>Đang tải dữ liệu...</p>;
    if (error) return <p>Có lỗi xảy ra!</p>;
    if (!booking) return null;

    // Happy path rõ ràng, dễ đọc
    return (
      <div className="status-box">
        <h2>Mã vé: {booking.id}</h2>
        <p>Trạng thái: {booking.status}</p>
      </div>
    );
  };
  ```

### 8. Giữ State ở vị trí thấp nhất có thể (State Colocation)
* **Chi tiết:** State thuộc về component nào thì hãy khai báo trực tiếp ở component đó. Đẩy state lên component cha quá cao (như Page hoặc Layout) khi không thực sự cần chia sẻ dữ liệu làm re-render toàn bộ giao diện và làm phình to code component cha.
* ❌ **Sai (x):**
  ```tsx
  // DashboardPage khai báo modal state để truyền xuống cho UserSettingsButton nằm tít bên trong
  const DashboardPage = () => {
    const [isSettingsOpen, setIsSettingsOpen] = useState(false);
    return (
      <div>
        <Sidebar />
        <Header onOpenSettings={() => setIsSettingsOpen(true)} />
        <SettingsModal open={isSettingsOpen} onClose={() => setIsSettingsOpen(false)} />
      </div>
    );
  };
  ```
* ✅ **Đúng (v):**
  ```tsx
  // Nâng state lên (Lift state up) chỉ khi thực sự có 2 component ngang hàng cần dùng chung.
  // Nếu chỉ có Header cần mở Settings, hãy để state ngay trong Header.
  const DashboardPage = () => {
    return (
      <div>
        <Sidebar />
        <Header />
      </div>
    );
  };

  const Header = () => {
    const [isSettingsOpen, setIsSettingsOpen] = useState(false);
    return (
      <header>
        <button onClick={() => setIsSettingsOpen(true)}>Cài đặt</button>
        <SettingsModal open={isSettingsOpen} onClose={() => setIsSettingsOpen(false)} />
      </header>
    );
  };
  ```

### 9. Đừng lạm dụng useMemo và useCallback (Tránh Tối Ưu Hóa Sớm)
* **Chi tiết:** React render cực kỳ nhanh và chi phí để React lưu trữ (memoize) cùng với so sánh mảng dependency đôi khi còn tốn tài nguyên hơn tính toán lại. Chỉ sử dụng khi: phép tính thực sự nặng (xử lý mảng hàng nghìn phần tử), giữ tham chiếu ổn định cho dependency array của useEffect (tránh loop vô hạn), hoặc truyền props xuống component con đã được bọc `React.memo`.
* ❌ **Sai (x):**
  ```tsx
  // Tránh lạm dụng cho các phép tính đơn giản hoặc event handler thông thường
  const doubledValue = useMemo(() => value * 2, [value]);
  const handleToggle = useCallback(() => setIsOpen((prev) => !prev), []);
  ```
* ✅ **Đúng (v):**
  ```tsx
  const doubledValue = value * 2;
  const handleToggle = () => setIsOpen((prev) => !prev);
  ```

### 10. Đẩy Logic phức tạp ra Custom Hook, giữ Component chỉ để render UI
* **Chi tiết:** Tách biệt rõ ràng giữa logic xử lý dữ liệu và logic render UI. Nếu một component chứa quá nhiều hook, function handle, state phức tạp, hãy tách toàn bộ logic đó sang một Custom Hook riêng để component JSX trở nên tinh gọn và dễ đọc.
* ❌ **Sai (x):**
  ```tsx
  const BrandInfoForm = () => {
    const [form] = Form.useForm();
    const [step, setStep] = useState(1);
    const { mutateAsync: submitBrand } = useSubmitBrand();

    useEffect(() => {
      // 50 dòng logic khởi tạo dữ liệu
    }, []);

    const handleFormSubmit = async (values: any) => {
      // 50 dòng logic xử lý nghiệp vụ, kiểm tra files...
    };

    return (
      <Form form={form} onFinish={handleFormSubmit}>
        {/* Rất nhiều dòng JSX phức tạp */}
      </Form>
    );
  };
  ```
* ✅ **Đúng (v):**
  ```tsx
  // Logic được đóng gói toàn bộ trong Custom Hook
  const BrandInfoForm = () => {
    const { form, step, handleFormSubmit } = useBrandInfoForm();

    return (
      <Form form={form} onFinish={handleFormSubmit}>
        {/* Component cực kỳ gọn gàng, tập trung render giao diện */}
      </Form>
    );
  };
  ```

### 11. Tránh lạm dụng Prop Spreading (`{...props}`)
* **Chi tiết:** Prop spreading có vẻ là một phím tắt tuyệt vời để gõ ít code hơn, nhưng nó là kẻ thù của sự rõ ràng (readability) và là ngọn nguồn của việc truyền thừa thãi attribute xuống DOM gây warning. Hãy tường minh truyền chính xác những gì component cần. Ngoại lệ duy nhất là khi bạn viết các Primitive/Reusable UI Components (như custom `<Button {...props} />`, `<Input {...props} />`).
* ❌ **Sai (x):**
  ```tsx
  // Không rõ UserProfile thực sự cần các trường dữ liệu nào, và có thể truyền thừa password/token xuống DOM
  const ProfileSection = ({ user }) => {
    return <UserProfile {...user} />;
  };
  ```
* ✅ **Đúng (v):**
  ```tsx
  // Tường minh các props truyền vào
  const ProfileSection = ({ user }) => {
    return (
      <UserProfile
        name={user.name}
        avatar={user.avatar}
        email={user.email}
      />
    );
  };
  ```

### 12. Không tự tạo "bánh xe" quản lý Form State
* **Chi tiết:** Việc tự khai báo useState cho từng input, tự viết hàm onChange, tự xử lý validation và hiển thị lỗi bằng tay... là cách nhanh nhất để làm rối tung một component và giảm hiệu năng (do gõ 1 ký tự là re-render cả form). Hãy sử dụng thư viện chuyên dụng như **React Hook Form**. Nó sử dụng Uncontrolled Components để giảm thiểu re-render, cú pháp cực kỳ gọn và tích hợp sẵn với các thư viện validation như Zod hay Yup.
* ❌ **Sai (x):**
  ```tsx
  const LoginForm = () => {
    const [email, setEmail] = useState('');
    const [password, setPassword] = useState('');
    const [error, setError] = useState('');

    const handleSubmit = (e) => {
      e.preventDefault();
      if (!email.includes('@')) {
        setError('Email không hợp lệ');
        return;
      }
      // Gọi API...
    };

    return (
      <form onSubmit={handleSubmit}>
        <input value={email} onChange={(e) => setEmail(e.target.value)} />
        <input value={password} onChange={(e) => setPassword(e.target.value)} />
        {error && <span>{error}</span>}
      </form>
    );
  };
  ```
* ✅ **Đúng (v):**
  ```tsx
  import { useForm } from 'react-hook-form';
  import { zodResolver } from '@hookform/resolvers/zod';

  const LoginForm = () => {
    const { register, handleSubmit, formState: { errors } } = useForm<LoginInput>({
      resolver: zodResolver(loginSchema)
    });

    const onSubmit = (data) => {
      // Gọi API...
    };

    return (
      <form onSubmit={handleSubmit(onSubmit)}>
        <input {...register('email')} />
        {errors.email && <span>{errors.email.message}</span>}
        
        <input type="password" {...register('password')} />
        {errors.password && <span>{errors.password.message}</span>}
      </form>
    );
  };
  ```

### 13. Đặt tên Boolean Props theo chuẩn (Boolean Naming Convention)
* **Chi tiết:** Tên biến quyết định tốc độ đọc hiểu code. Luôn bắt đầu các biến/props kiểu boolean bằng các tiền tố như `is`, `has`, `should`, hoặc `can`. Cách này giúp dòng lệnh logic đọc xuôi tai và dễ hiểu như một câu tiếng Anh/tiếng Việt bình thường.
* ❌ **Sai (x):**
  ```tsx
  // Danh từ hoặc động từ không rõ là boolean, dễ gây nhầm lẫn với object/function
  const UserWidget = ({ loading, error, modal, showBanner }) => {
    if (loading) return <Spinner />;
    // ...
  };
  ```
* ✅ **Đúng (v):**
  ```tsx
  // Rõ ràng, tường minh là kiểu boolean
  const UserWidget = ({ isLoading, hasError, isModalOpen, shouldShowBanner }) => {
    if (isLoading) return <Spinner />;
    // ...
  };
  ```
