# Git Workflow — OMoTickBS

> Hướng dẫn commit convention, PR process, và code review etiquette.

---

## 1. Conventional Commits

Format: `{type}({scope}): {summary}`

```
feat(booking): add POST /bookings endpoint with seat hold
^    ^          ^
│    │          └─ summary: imperative, lowercase, max 72 chars
│    └─────────── scope: module name
└──────────────── type: feat | fix | docs | style | refactor | test | chore
```

### Type definitions

| Type | Dùng khi |
|---|---|
| `feat` | Thêm tính năng mới |
| `fix` | Sửa bug |
| `docs` | Thay đổi documentation |
| `style` | Format code, không thay đổi logic |
| `refactor` | Refactor không thêm tính năng / sửa bug |
| `test` | Thêm hoặc sửa tests |
| `chore` | Build process, dependencies, CI config |
| `perf` | Cải thiện performance |

### Scope conventions

| Scope | Áp dụng cho |
|---|---|
| `auth` | Xác thực, JWT, login/logout |
| `user` | Profile, account management |
| `brand` | Brand management |
| `cinema` | Cinema + KYB |
| `movie` | Movie catalog, distribution |
| `room` | Room, seat type, seat |
| `screening` | Screening schedule |
| `booking` | Booking, seat hold |
| `payment` | Payment, webhooks |
| `loyalty` | Points, vouchers |
| `notification` | Email, push notifications |
| `event` | Cinema events |
| `config` | Configs, security, CORS |
| `deps` | Dependency updates |

### Ví dụ commit messages

```bash
feat(booking): add seat hold logic with Redis SETNX
fix(payment): handle duplicate VNPay webhook idempotency
feat(kyb): add KYB document upload endpoint
test(booking): add unit tests for SeatHoldService
docs(api): update booking endpoints in api-spec.md
chore(deps): upgrade spring-boot to 3.3.0
refactor(auth): extract JWT utility class
perf(screening): add index on screenings.start_time
```

---

## 2. Commit Best Practices

- **Atomic commits:** Mỗi commit thực hiện 1 thay đổi logic duy nhất
- **Không commit:** Debug logs, commented-out code, `.env` files, IDE config
- **Không squash manually** trong local — để CI tự squash khi merge PR
- **Body khi cần thiết:** Giải thích WHY (không phải WHAT) nếu change phức tạp

```bash
# Good: atomic, clear scope
git commit -m "feat(listing): show seat map overlay with held/booked status"

# Bad: vague, multiple concerns
git commit -m "update stuff and fix bugs"
```

---

## 3. Pull Request Process

### 3.1 PR Template

Khi tạo PR, điền đầy đủ template (`.github/pull_request_template.md`):

```markdown
## Summary
<!-- Mô tả ngắn gọn những gì PR này làm -->

## Task Reference
<!-- BE-001, FE-015, etc. -->

## Changes
- [ ] API endpoint changes
- [ ] Database schema changes (Flyway migration included)
- [ ] Unit tests added/updated
- [ ] Integration tests added/updated
- [ ] Documentation updated

## Testing Steps
<!-- Hướng dẫn reviewer tự test manually -->

## Screenshots (if UI changes)
```

### 3.2 PR Size Guidelines

| Size | Lines changed | Hành động |
|---|---|---|
| Small | < 200 | Merge ngay sau review |
| Medium | 200–500 | Review kỹ, có thể chia nhỏ |
| Large | > 500 | **Phải** chia thành nhiều PR nhỏ hơn |

### 3.3 PR Checklist (tự kiểm tra trước khi submit)

```
✅ CI checks pass (build + tests)
✅ No console.log / System.out.println / debug code
✅ No .env secrets committed
✅ Migrations không sửa file cũ (chỉ thêm file mới)
✅ DTO validation annotations đầy đủ (@NotNull, @Size...)
✅ Error handling qua AppException, không throw RuntimeException raw
✅ Unit tests cover happy path + error path chính
✅ API response wrap trong ApiResponse<T>
```

---

## 4. Code Review Etiquette

### Reviewer

- Review trong 24h (working day)
- Comment cụ thể: đề xuất thay đổi hoặc giải thích lý do
- Dùng prefix để phân loại comment:
  - `nit:` — minor style, không blocking
  - `question:` — muốn hiểu, không blocking
  - `suggestion:` — cải thiện optional
  - `blocker:` — phải fix trước khi merge
- Approve khi không còn blocker nào

### Author

- Respond mọi comment (ít nhất ✅ khi đồng ý, 💬 giải thích khi không đồng ý)
- Không merge khi có blocker chưa resolve
- Re-request review sau khi fix blockers

---

## 5. Merge Strategy

| Branch | Merge strategy |
|---|---|
| `feature/*` → `develop` | Squash and merge |
| `develop` → `main` | Merge commit (giữ history rõ ràng) |
| `hotfix/*` → `main` | Squash and merge |

---

## 6. Git Config Recommended

```bash
# Thiết lập identity
git config --global user.name "Your Name"
git config --global user.email "your@email.com"

# Default branch
git config --global init.defaultBranch main

# Pull rebase (tránh unnecessary merge commits)
git config --global pull.rebase true

# Auto-setup remote tracking
git config --global push.autoSetupRemote true
```
