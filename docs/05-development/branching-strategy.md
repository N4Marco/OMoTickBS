# Branching Strategy — OMoTickBS

> Dựa trên **Trunk-based development** với short-lived feature branches.  
> `main` luôn deployable. Mọi thay đổi đi qua Pull Request.

---

## 1. Branch Model

```
main                     ← Production-ready. Protected. Deploy via CI/CD.
│
└── develop              ← Integration branch. Auto-deploy to Staging.
    │
    ├── feature/BE-001-auth-jwt
    ├── feature/FE-015-seat-map-ui
    ├── fix/BE-022-payment-webhook-duplicate
    ├── hotfix/BE-089-booking-expiry-bug
    └── chore/update-dependencies
```

---

## 2. Branch Naming Convention

Format: `{type}/{scope}-{ticket-id}-{short-description}`

| Type | Dùng khi | Ví dụ |
|---|---|---|
| `feature/` | Tính năng mới | `feature/BE-001-auth-jwt` |
| `fix/` | Bug fix trên develop | `fix/BE-022-webhook-duplicate` |
| `hotfix/` | Bug fix khẩn cấp trên production | `hotfix/BE-089-booking-expiry` |
| `chore/` | Maintenance, deps update, config | `chore/upgrade-spring-boot-3.3` |
| `docs/` | Chỉ thay đổi tài liệu | `docs/update-api-spec` |
| `refactor/` | Refactor không thay đổi behavior | `refactor/BE-060-extract-seat-hold-service` |

**Scope convention:**
- `BE-{number}` — Backend task
- `FE-{number}` — Frontend task
- Số thứ tự từ `task-breakdown.md`

---

## 3. Branch Protection Rules

### `main`
- ✅ Require Pull Request (không direct push)
- ✅ Require 1 approving review từ codeowner
- ✅ Require all status checks pass (CI pipeline)
- ✅ Require linear history (no merge commits → Squash merge)
- ✅ Require branches to be up to date before merging
- ❌ No force push
- ❌ No deletion

### `develop`
- ✅ Require Pull Request (không direct push)
- ✅ Require 1 approving review
- ✅ Require CI checks pass
- ✅ Squash merge only
- ❌ No force push

---

## 4. Quy trình làm việc

```
1. Pull develop mới nhất
   git checkout develop && git pull origin develop

2. Tạo branch từ develop
   git checkout -b feature/BE-005-create-booking-api

3. Code, commit theo Conventional Commits
   git commit -m "feat(booking): add POST /bookings endpoint"

4. Push và tạo Pull Request → develop
   git push origin feature/BE-005-create-booking-api

5. Sau khi PR merge vào develop:
   - GitHub Actions tự deploy lên Staging
   - QA test trên Staging

6. Khi Staging stable: tạo PR từ develop → main
   - Yêu cầu 1 reviewer approval + manual trigger deploy
```

---

## 5. Release Strategy

Không dùng release branches trong V1 (monorepo nhỏ, team nhỏ).

**Release flow:**
```
develop (tested) → PR → main → GitHub Release tag vx.y.z → Production deploy
```

**Versioning:** [Semantic Versioning](https://semver.org/) `MAJOR.MINOR.PATCH`
- `MAJOR`: Breaking API change
- `MINOR`: New feature, backward compatible
- `PATCH`: Bug fix

---

## 6. Hotfix Flow

Khi có lỗi nghiêm trọng trên Production:

```
1. Tạo hotfix branch từ main (không từ develop)
   git checkout main && git pull
   git checkout -b hotfix/BE-089-booking-expiry-bug

2. Fix và test

3. PR vào main → deploy Production

4. Cherry-pick hoặc merge hotfix vào develop
   git checkout develop
   git merge hotfix/BE-089-booking-expiry-bug
```

---

## 7. Stale Branch Cleanup

- Branch đã merge > 7 ngày → auto-delete (GitHub setting: "Automatically delete head branches")
- Branch không có activity > 30 ngày → tác giả tự xóa hoặc raise trong sprint
