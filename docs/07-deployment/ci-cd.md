# CI/CD — OMoTickBS

> GitHub Actions pipelines cho automation build, test, và deploy.

---

## 1. Tổng quan Pipeline

```
Pull Request → develop    ─── PR Gate Pipeline ──────────── BLOCKING
Push → develop            ─── Deploy to Staging ─────────── Auto
PR develop → main         ─── Release Gate ──────────────── Auto + Manual Approval
Merge → main              ─── Deploy to Production ─────── Manual Trigger
```

---

## 2. PR Gate Pipeline (`pr-gate.yml`)

**Trigger:** Pull Request vào `develop` hoặc `main`

```yaml
name: PR Gate

on:
  pull_request:
    branches: [develop, main]

jobs:
  backend-check:
    name: Backend Build & Test
    runs-on: ubuntu-latest
    services:
      postgres:
        image: postgres:16
        env:
          POSTGRES_DB: omotickbs_test
          POSTGRES_USER: test_user
          POSTGRES_PASSWORD: test_pass
        ports: ["5432:5432"]
      redis:
        image: redis:7
        ports: ["6379:6379"]
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: 'maven'
      - name: Build & run tests
        run: mvn --batch-mode verify -Dspring.profiles.active=test
        working-directory: OMoTickBS-Server
      - name: Upload coverage report
        uses: actions/upload-artifact@v4
        with:
          name: coverage-report
          path: OMoTickBS-Server/target/site/jacoco/

  frontend-check:
    name: Frontend Build & Test
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-node@v4
        with:
          node-version: '20'
      - uses: pnpm/action-setup@v3
        with:
          version: 9
      - run: pnpm install --frozen-lockfile
        working-directory: OMoTickBS-Client
      - run: pnpm test --run
        working-directory: OMoTickBS-Client
      - run: pnpm build
        working-directory: OMoTickBS-Client

  security-scan:
    name: Dependency Security Scan
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Backend CVE scan
        run: mvn org.owasp:dependency-check-maven:check -DfailBuildOnCVSS=7
        working-directory: OMoTickBS-Server
      - name: Frontend audit
        run: pnpm audit --audit-level=high
        working-directory: OMoTickBS-Client
```

**Kết quả phải PASS để PR được merge:**
- ✅ Tất cả unit + integration tests pass
- ✅ `pnpm build` không có lỗi
- ✅ Không có CVE severity HIGH/CRITICAL trong dependencies

---

## 3. Deploy to Staging (`deploy-staging.yml`)

**Trigger:** Push vào `develop` (sau khi PR merge)

```yaml
name: Deploy to Staging

on:
  push:
    branches: [develop]

jobs:
  deploy-backend:
    name: Build & Deploy Backend to Staging
    runs-on: ubuntu-latest
    environment: staging
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: 'maven'
      - name: Build JAR
        run: mvn --batch-mode package -DskipTests
        working-directory: OMoTickBS-Server
      - name: Build Docker image
        run: |
          docker build -t omotickbs-server:${{ github.sha }} ./OMoTickBS-Server
          docker tag omotickbs-server:${{ github.sha }} ${{ secrets.REGISTRY }}/omotickbs-server:staging
      - name: Push to registry
        run: docker push ${{ secrets.REGISTRY }}/omotickbs-server:staging
      - name: Deploy to Staging server
        uses: appleboy/ssh-action@v1
        with:
          host: ${{ secrets.STAGING_HOST }}
          username: ${{ secrets.STAGING_USER }}
          key: ${{ secrets.STAGING_SSH_KEY }}
          script: |
            docker pull ${{ secrets.REGISTRY }}/omotickbs-server:staging
            docker compose -f /app/docker-compose.staging.yml up -d --no-deps backend
            sleep 15
            curl -f http://localhost:8080/actuator/health || exit 1

  deploy-frontend:
    name: Build & Deploy Frontend to Staging
    runs-on: ubuntu-latest
    environment: staging
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-node@v4
        with: { node-version: '20' }
      - uses: pnpm/action-setup@v3
        with: { version: 9 }
      - run: pnpm install --frozen-lockfile
        working-directory: OMoTickBS-Client
      - name: Build
        env:
          VITE_API_BASE_URL: ${{ secrets.STAGING_API_URL }}
        run: pnpm build
        working-directory: OMoTickBS-Client
      - name: Deploy to CDN/Hosting
        run: |
          # Example: deploy to Cloudflare Pages or self-hosted nginx
          rsync -avz dist/ ${{ secrets.STAGING_USER }}@${{ secrets.STAGING_HOST }}:/var/www/omotickbs-staging/
        working-directory: OMoTickBS-Client

  smoke-test:
    name: Staging Smoke Test
    needs: [deploy-backend, deploy-frontend]
    runs-on: ubuntu-latest
    steps:
      - name: Health check
        run: |
          curl -f ${{ secrets.STAGING_API_URL }}/actuator/health
          echo "Staging deploy complete"
```

---

## 4. Release Gate & Production Deploy

### 4.1 Release Gate (PR `develop → main`)

Khi tạo PR từ `develop` vào `main`, pipeline `pr-gate.yml` chạy lại **toàn bộ**.

Thêm vào đó:
```yaml
  e2e-staging:
    name: Cypress E2E on Staging
    runs-on: ubuntu-latest
    environment: staging
    steps:
      - uses: actions/checkout@v4
      - uses: cypress-io/github-action@v6
        with:
          working-directory: OMoTickBS-Client
          config: baseUrl=${{ secrets.STAGING_URL }}
          spec: cypress/e2e/**/*.cy.ts
        env:
          CYPRESS_MEMBER_EMAIL: ${{ secrets.TEST_MEMBER_EMAIL }}
          CYPRESS_MEMBER_PASSWORD: ${{ secrets.TEST_MEMBER_PASSWORD }}
```

**Yêu cầu để merge `develop → main`:**
- ✅ PR Gate pass
- ✅ Cypress E2E pass trên Staging
- ✅ 1 reviewer approval
- ✅ Team lead sign-off (via GitHub Environment "production" protection rule)

### 4.2 Production Deploy (`deploy-production.yml`)

**Trigger:** Push vào `main` (sau khi PR merge)  
**Yêu cầu:** Manual approval từ `production` environment

```yaml
name: Deploy to Production

on:
  push:
    branches: [main]

jobs:
  deploy-production:
    name: Production Deploy
    runs-on: ubuntu-latest
    environment:
      name: production
      url: https://omotickbs.vn
    steps:
      - uses: actions/checkout@v4
      - name: Build production JAR
        run: mvn --batch-mode package -DskipTests -Pprod
        working-directory: OMoTickBS-Server
      - name: Build & push production image
        run: |
          docker build -t ${{ secrets.REGISTRY }}/omotickbs-server:${{ github.sha }} ./OMoTickBS-Server
          docker push ${{ secrets.REGISTRY }}/omotickbs-server:${{ github.sha }}
      - name: Deploy to Production
        uses: appleboy/ssh-action@v1
        with:
          host: ${{ secrets.PROD_HOST }}
          username: ${{ secrets.PROD_USER }}
          key: ${{ secrets.PROD_SSH_KEY }}
          script: |
            docker pull ${{ secrets.REGISTRY }}/omotickbs-server:${{ github.sha }}
            docker compose -f /app/docker-compose.prod.yml up -d --no-deps backend
            # Health check with retry
            for i in 1 2 3 4 5; do
              curl -f http://localhost:8080/actuator/health && break
              sleep 10
            done
      - name: Create GitHub Release
        uses: ncipollo/release-action@v1
        with:
          tag: ${{ github.run_number }}
          name: "Release ${{ github.run_number }}"
          generateReleaseNotes: true
```

---

## 5. Rollback Strategy

**Scenario:** Production deploy thất bại hoặc critical bug sau deploy

```bash
# Rollback backend to previous image tag
docker pull $REGISTRY/omotickbs-server:$PREVIOUS_SHA
docker compose up -d --no-deps backend

# Database rollback: Flyway không tự rollback
# Cần script undo migration thủ công: V{n}__undo_{description}.sql
```

**Automated rollback trigger:** Nếu health check fail sau deploy, script tự rollback về image tag trước đó.

---

## 6. GitHub Repository Settings Checklist

```
Environments:
  ✅ staging — All branches, no protection
  ✅ production — Required reviewers: [team-lead], branch: main only

Branch protection (main):
  ✅ Require PR + approvals
  ✅ Require status checks: backend-check, frontend-check, security-scan
  ✅ No direct push

Secrets (staging):
  STAGING_HOST, STAGING_USER, STAGING_SSH_KEY
  STAGING_API_URL, STAGING_URL
  REGISTRY (container registry URL)

Secrets (production):
  PROD_HOST, PROD_USER, PROD_SSH_KEY
  (all payment live keys, Cloudinary prod, etc.)
```
