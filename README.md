# LinkTrack — URL Shortener & Analytics Platform

LinkTrack is a full-stack URL Shortener, QR Code Generator, and Click Analytics Platform built with **Java 21**, **Spring Boot 4.2**, **Spring Security + JWT**, **MySQL**, **Redis** (optional/production mode), and **React + Vite + Recharts**.

---

## Architecture Overview

```
LINK-TRACK/
├── LINK-BACKEND/linktrack/       # Spring Boot 4.2 REST API & Redirect Engine
│   └── src/main/java/com/linktrack/linktrack/
│       ├── config/               # AppProperties, SecurityConfig (JWT + CORS + Headers)
│       ├── controller/           # AuthController, UrlController, RedirectController, DashboardController
│       ├── dto/                  # Request/Response DTOs & ApiResponse/ErrorResponse envelopes
│       ├── entity/               # User, Url, ClickAnalytics, Role
│       ├── exception/            # Domain exceptions & @RestControllerAdvice handler
│       ├── repository/           # Spring Data JPA repositories & analytics aggregations
│       ├── security/             # JwtService, JwtAuthenticationFilter, RateLimiter, TokenRevocation
│       └── service/              # AuthService, UrlService, AnalyticsService, QrCodeService, Cache, Scheduler
├── LINK-FRONTEND/                # React 19 + Vite SaaS Dashboard
│   └── src/
│       ├── components/           # Reusable UI, forms, tables, modals, Recharts visualizations
│       ├── context/              # AuthContext, ToastContext
│       ├── hooks/                # useAuth, useToast, useDebounce
│       ├── pages/                # Public & authenticated SaaS pages
│       ├── services/             # Centralized Axios client & API modules
│       ├── styles/               # CSS design tokens & global responsive layout
│       └── utils/                # Validation, formatting, error extraction
└── docker-compose.yml            # Optional MySQL + Redis services
```

---

## Core Features

- **Authentication & Security:** Registration (with BCrypt timing equalization and generic error message), login (per-IP and per-email rate limiting), logout (token revocation), password change (rate-limited, increments `tokenVersion` to invalidate all prior sessions while refreshing the current session), BCrypt password hashing (cost 12), stateless JWT authentication, ownership validation, URL scheme & self-domain validation, optional Safe Browsing v4 lookup (`GOOGLE_SAFE_BROWSING_API_KEY`), admin takedown endpoint (`PATCH /api/admin/urls/{id}/takedown`), and redirect rate limiting.
  - *Security & deployment notes:*
    - Without an email/SMTP verification step, immediate-login registration APIs still reveal account existence via `201` vs `400`. Production deployments requiring strict anti-enumeration should add an SMTP verification flow returning `202 Accepted` for all emails.
    - Per-email login rate limiting slows credential stuffing across IPs, with the trade-off that repeated failed attempts targeting an address can temporarily lock that email for 10 minutes.
    - Behind a reverse proxy (e.g., Nginx), configure `FORWARD_HEADERS_STRATEGY=native` (or `framework`) with trusted proxy settings; otherwise all visitors share the proxy IP for rate limiting.
    - Google Safe Browsing v4 Lookup API is deprecated and for non-commercial use; use Safe Browsing v5 or Google Cloud Web Risk API for commercial production deployments.
- **URL Shortening & Lifecycle:** Collision-safe Base62 (`SecureRandom`) code generation, validated custom aliases, activation/deactivation toggles, expiration timestamps, scheduled automatic expiration (`LinkExpirationScheduler`), and soft deletion that preserves historical analytics.
- **Click Analytics:** Records click timestamp, referrer host, browser, OS, device type, trusted proxy country header (when available, never fabricated), and salted SHA-256 IP hash (approximate unique visitors without storing or exposing raw IPs). Supports `7d`, `30d`, `90d`, and `all` date filters with daily/monthly Recharts visualizations.
- **QR Code Generation:** Server-side ZXing PNG generation (`GET /api/urls/{id}/qr`) with preview and one-click PNG download.
- **Redis Scaling Mode:** Set `REDIS_ENABLED=true` to switch short-code redirect caching, rate limiting, and JWT logout revocation from in-memory stores to Redis automatically.

---

## Security & Token Storage Trade-offs

LinkTrack uses **Authorization Bearer JWT tokens** stored in browser **`sessionStorage`** (with a 15-minute inactivity timeout and per-boot server instance verification):
- **Session lifecycle:** Closing the browser tab clears `sessionStorage` automatically, restarting the backend rotates the server boot ID (`bid` claim) to invalidate prior sessions, and inactivity beyond `JWT_IDLE_TIMEOUT_MS` / `VITE_IDLE_TIMEOUT_MINUTES` (15 minutes default) ends the session on both client and server while active page refreshes stay signed in.
- **Advantages:** Simple cross-origin API integration (`localhost:5173` → `localhost:8080`), no CSRF token synchronization required, and clean support for mobile/API clients.
- **Trade-offs:** Any JavaScript executing in the origin can read `sessionStorage`, making strict XSS prevention (React escaping, `http`/`https`-only URL validation, `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`) essential. For higher-security deployments, tokens can be moved to `HttpOnly; Secure; SameSite=Lax` cookies alongside CSRF protection.

---

## Database Schema (`linktrack_db`)

- `users`: `id`, `name`, `email` (`uk_users_email`), `password` (BCrypt), `role`, `created_at`, `updated_at`
- `urls`: `id`, `user_id` (`fk_urls_user`), `original_url`, `short_code` (`uk_urls_short_code`), `custom_alias` (`uk_urls_custom_alias`), `title`, `description`, `total_clicks`, `is_active`, `is_deleted`, `expires_at`, `deleted_at`, `created_at`, `updated_at`
- `click_analytics`: `id`, `url_id` (`fk_click_analytics_url`), `clicked_at`, `referrer`, `browser`, `operating_system`, `device_type`, `country`, `anonymized_ip_hash`

---

## Local Setup & Running

### 1. Database Setup
Ensure MySQL is running and `linktrack_db` exists:
```sql
CREATE DATABASE IF NOT EXISTS linktrack_db;
```

### 2. Backend (`LINK-BACKEND/linktrack`)
Copy [application-example.properties](LINK-BACKEND/linktrack/src/main/resources/application-example.properties) or export environment variables (never commit secrets):
```bash
export DB_URL=jdbc:mysql://localhost:3306/linktrack_db
export DB_USERNAME=root
export DB_PASSWORD=""
export JWT_SECRET="$(openssl rand -base64 48)"
export IP_HASH_SALT="$(openssl rand -hex 32)"

cd LINK-BACKEND/linktrack
./mvnw spring-boot:run
```
Optional Redis mode (requires `MYSQL_ROOT_PASSWORD` and `REDIS_PASSWORD`):
```bash
export MYSQL_ROOT_PASSWORD="$(openssl rand -base64 24)"
export REDIS_PASSWORD="$(openssl rand -base64 24)"
docker compose up -d redis
export REDIS_ENABLED=true
```
> **Upgrading an existing MySQL Docker volume:** `MYSQL_ROOT_PASSWORD` applies only when the `mysql_data` volume is first created. If upgrading an existing empty-password volume, set a password manually:
> ```sql
> ALTER USER 'root'@'%' IDENTIFIED BY 'your-strong-password';
> ALTER USER 'root'@'localhost' IDENTIFIED BY 'your-strong-password';
> FLUSH PRIVILEGES;
> ```

### 3. Frontend (`LINK-FRONTEND`)
```bash
cd LINK-FRONTEND
cp .env.example .env
npm install
npm run dev
```
Open `http://localhost:5173`.

---

## REST API Reference

### Authentication
- `POST /api/auth/register` — Create account & receive JWT
- `POST /api/auth/login` — Authenticate & receive JWT
- `GET /api/auth/me` — Current user profile
- `POST /api/auth/logout` — Revoke current JWT
- `POST /api/auth/change-password` — Update password

### URL Management (Authenticated)
- `POST /api/urls` — Create short URL or custom alias
- `GET /api/urls?search=&status=ALL&sortBy=createdAt&sortDir=desc&page=0&size=10` — Paginated listing
- `GET /api/urls/{id}` — URL details
- `PUT /api/urls/{id}` — Update URL metadata
- `PATCH /api/urls/{id}/status` — Activate / deactivate URL
- `DELETE /api/urls/{id}` — Soft-delete URL (preserves analytics)
- `GET /api/urls/{id}/analytics?range=30d` — Per-URL analytics
- `GET /api/urls/{id}/qr?size=300&download=false` — PNG QR code

### Dashboard (Authenticated)
- `GET /api/dashboard/summary`
- `GET /api/dashboard/clicks?range=30d&granularity=daily`
- `GET /api/dashboard/top-links?limit=5`
- `GET /api/dashboard/referrers?range=30d`
- `GET /api/dashboard/devices?range=30d`
- `GET /api/dashboard/browsers?range=30d`
- `GET /api/dashboard/countries?range=30d`

### Public Redirection
- `GET /{shortCode}` — Redirects (`302 Found`) if active and not expired/deleted, and records click analytics

---

## Testing

### Backend (isolated H2 MySQL-mode test profile — does not modify `linktrack_db`)
```bash
cd LINK-BACKEND/linktrack
./mvnw test
```

### Frontend
```bash
cd LINK-FRONTEND
npm run lint
npm test
npm run build
```
