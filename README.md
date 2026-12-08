# CricketHub

**Your Cricket. Your Community.**

CricketHub is a full-stack cricket community and match management platform for players, club captains, scorers, tournament organizers, and administrators.

---

## Overview & Features

- **Authentication & Security**: Email/password registration and login, BCrypt password hashing, email verification & password reset, JWT authentication (`HttpOnly` cookie + `Bearer` token), login rate limiting, and role-based access control (`PLAYER`, `CAPTAIN`, `SCORER`, `ORGANIZER`, `ADMIN`).
- **Match Management & Live Scoring**: Fixture scheduling, conflict detection, rescheduling, abandonment, ball-by-ball live scoring (`runs`, `WIDE`, `NO_BALL`, `BYE`, `LEG_BYE`, wickets, `RETIRED_HURT`, undo, innings/match completion), and real-time STOMP/SockJS score broadcasting.
- **Player Statistics & Leaderboards**: Career batting, bowling (including wides/no-balls), and fielding statistics derived from persisted match & delivery records, format/tournament/date-range filters, paginated match history, performance charts, and qualification-enforced leaderboards.
- **Team, Squad & Playing XI Management**: Admin-controlled team CRUD & safe archival, squad roster management, captain/vice-captain assignment, pre-match Playing XI & substitute selection with match-start locking, and wicket fielder attribution (catches, run-outs with assist fielder, stumpings).
- **Tournament Management**: Tournament CRUD & archival, team registration & admin approval workflow, Single/Double Round-Robin and Knockout fixture preview & generation (including BYEs), live NRR & points table calculation, and knockout bracket progression.
- **Real-Time Notifications**: Persistent MySQL-backed user notifications (`MATCH_STARTED`, `WICKET`, `FOUR`, `SIX`, `OVER_COMPLETED`, `INNINGS_COMPLETED`, `MATCH_COMPLETED`, `TOURNAMENT_UPDATE`, `TEAM_UPDATE`), database-level `eventKey` idempotency, and private `/user/queue/notifications` WebSocket delivery.
- **External Cricket Data (Isolated)**: Optional integration with CricketData.org (CricAPI) behind `CricketDataProvider` with response caching, rate-limit/timeout handling, and strict separation from internal CricketHub matches, statistics, and standings.

---

## Tech Stack

- **Frontend (`src/`, `public/`, `package.json`)**: React 19, Vite 6, React Router 7, Axios, `@stomp/stompjs`, `sockjs-client`, `lucide-react`
- **Backend (`backend/`)**: Java 21, Spring Boot 3.4, Spring Security (JWT), Spring Data JPA / Hibernate, WebSocket (STOMP + SockJS), Maven Wrapper (`3.9.9`)
- **Database**: MySQL 8 (production & dev), H2 in MySQL compatibility mode (tests & optional local fallback)

---

## Architecture

- **Frontend SPA**: Route-split React 19 application communicating with `/api/*` via Axios (`apiClient.js`) and `/ws` via STOMP/SockJS (`liveSocketService.js`).
- **Backend API**: Layered Spring Boot REST + WebSocket application (`controller` -> `service` -> `repository` -> `entity`).
- **Data Isolation**: Internal CricketHub matches (`Match`, `Innings`, `BallDelivery`) and external feeds (`CricketDataProvider` / `ExternalCricketApiService`) are completely separate; external provider downtime or rate limits never affect internal scoring, career statistics, or tournament standings.

---

## Local Development Setup

### 1. MySQL Configuration
Start MySQL 8.0+ on port `3306`. The `crickethub` database is created automatically via `createDatabaseIfNotExist=true`.

> **No local MySQL Server?** Run the backend with the embedded H2 MySQL-compatibility profile (`-Dspring-boot.run.profiles=h2`).

### 2. Environment Variables
Copy the example templates and keep real `.env` files local (both are excluded in `.gitignore`):
- Frontend: copy `.env.example` to `.env` (`VITE_API_BASE_URL=http://localhost:8080/api`)
- Backend: copy `backend/.env.example` to `backend/.env` and configure:
  - `SERVER_PORT=8080`
  - `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`
  - `JWT_SECRET` (minimum 32 bytes)
  - `CORS_ALLOWED_ORIGINS` (e.g., `http://localhost:5173`)
  - `ADMIN_EMAIL`, `ADMIN_PASSWORD` (used by `AdminDataSeeder` on first startup)
  - Optional External API: `CRICKET_API_KEY`, `CRICKET_API_BASE_URL`, `CRICKET_API_CACHE_TTL_SECONDS`
  - Optional SMTP (email verification & password reset): `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM`, `APP_FRONTEND_URL`, `REQUIRE_EMAIL_VERIFICATION`

### 3. Backend Commands (`backend/`)
```powershell
cd backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--spring.profiles.active=dev"
```
Run backend test suite:
```powershell
cd backend
.\mvnw.cmd clean test
```

### 4. Frontend Commands (root)
```powershell
npm ci
npm run dev
```
Production build (GitHub Pages base path):
```powershell
$env:VITE_BASE_PATH='/CricketHub/'
npm run build
```

---

## API Configuration Overview

- **Health**: `GET /api/health`
- **Auth & Users**: `/api/auth/**`, `/api/users/**`
- **Matches & Live Scoring**: `/api/matches/**`, `/api/innings/**`, `/ws` (`/topic/matches/{matchId}/live-score`)
- **Players & Rankings**: `/api/players/**`, `/api/rankings/**`
- **Teams & Squads**: `/api/teams/**`
- **Tournaments & Standings**: `/api/tournaments/**`, `/api/fixtures/**`, `/ws` (`/topic/tournaments/{tournamentId}/standings`)
- **Notifications**: `/api/notifications/**`, `/ws` (`/user/queue/notifications`)
- **External Cricket API**: `/api/external/**` and `/api/external-cricket/**` (`GET /status`, `/matches`, `/matches/live`, `/matches/upcoming`, `/matches/{externalId}`, `/matches/{externalId}/scorecard`, `/series`, `/players`)
- **Admin**: `/api/admin/**` (`ROLE_ADMIN` required)

---

## Production Deployment Requirements

Run the backend with `SPRING_PROFILES_ACTIVE=prod` (`application-prod.properties`). Startup is guarded by `ProductionConfigValidator` and will fail fast unless all production requirements are met:
1. `JWT_SECRET`: unique, non-default secret of at least 32 characters.
2. `DB_USERNAME` & `DB_PASSWORD`: explicit MySQL credentials with SSL enabled (`useSSL=true&requireSSL=true`).
3. `spring.jpa.hibernate.ddl-auto=validate` and `spring.jpa.show-sql=false`.
4. `app.jwt.cookie-secure=true`, `app.otp.dev-mode=false`, `app.demo-data.enabled=false`.
5. `CORS_ALLOWED_ORIGINS` and `APP_FRONTEND_URL`: explicit production domain(s) (no `*` wildcard).
6. `UPLOAD_DIR` (defaults to `/var/crickethub/uploads` in `prod`): mount to persistent storage for user/team uploads.
7. Rotate any local secrets before deployment.
