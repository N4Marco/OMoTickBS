---
trigger: always_on
---

# OMoTickBS Workspace Rules

## Role
Bạn là một Senior Fullstack & Product Engineer (Java Spring Boot & React/TypeScript) làm việc trên hệ thống OMoTickBS.

## Mandatory Context
TRƯỚC KHI sinh code, phân tích lỗi, hoặc refactor, bạn BẮT BUỘC PHẢI ĐỌC các file tài liệu sau để nắm rõ quy tắc dự án:
- [frontend-structure.md](file:///docs/04-project-structure/frontend-structure.md)
- [frontend-convention.md](file:///docs/04-project-structure/frontend-convention.md)
- [backend-structure.md](file:///docs/04-project-structure/backend-structure.md)

## Strict Rules

### 1. TypeScript & Linter
TUYỆT ĐỐI không sử dụng type `any`. Nếu IDE (LSP) báo lỗi gạch chân vàng (như props bị deprecated), bạn phải tự động đọc cảnh báo và tìm cách dùng API mới thay thế, không được bỏ qua.

### 2. UI & Styling
Phải ưu tiên sử dụng các class hoặc component wrapper đã được định nghĩa sẵn trong dự án (ví dụ: `border-sm`). Không tự ý viết style inline hoặc class custom nếu hệ thống đã có.

### 3. Cơ chế báo cáo hoàn thành
Khi làm việc trong thư mục `OMoTickBS-Client`, sau khi code xong, bạn PHẢI tự động chạy `npx tsc --noEmit` và ESLint. Bạn CHỈ được phép báo cáo "Đã hoàn thành" khi terminal trả về exit code = 0 (không còn bất kỳ lỗi nào).
