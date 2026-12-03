# CricketHub

**Your Cricket. Your Community.**

CricketHub is a full-stack cricket community platform for players, club captains, tournament organizers, and administrators.

---

## Tech Stack

- **Frontend (`src/`, `public/`, `package.json`)**: React 19 + Vite + React Router 7 + Axios + STOMP/SockJS + Lucide React
- **Backend (`backend/`)**: Java 21 + Spring Boot 3.4 + Spring Security (JWT HttpOnly Cookie + Bearer) + Spring Data JPA + WebSocket (STOMP) + MySQL 8

---

## Setup & Running Locally (Windows)

### 1. MySQL Database
Start MySQL 8.0+ on port `3306`. The `crickethub` database is auto-created via `createDatabaseIfNotExist=true`.

> **No local MySQL Server?** You can run the backend immediately with the embedded **H2 (MySQL compatibility mode)** profile (`-Dspring-boot.run.profiles=h2`).

### 2. Backend (`backend/`)
Spring Boot loads `backend/.env` automatically via `spring.config.import=optional:file:.env[.properties]`.
Copy `backend/.env.example` to `backend/.env` and set your MySQL & Admin credentials, then start the backend with the included Maven Wrapper (no global Maven install required):

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Or run with the H2 fallback profile:
```powershell
cd backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=h2"
```

- API runs on `http://localhost:8080` (`GET /api/health`).
- On first startup, `AdminDataSeeder` creates the single `ADMIN` account using `ADMIN_EMAIL` / `ADMIN_PASSWORD`. All other tables start empty.
- Spring profiles: `application-dev.properties` (`ddl-auto=update`), `application-prod.properties` (`ddl-auto=validate`), and `application-h2.properties` (local H2 MySQL-mode fallback).

### 3. Frontend (`crickethub/`)
Copy `.env.example` to `.env` (`VITE_API_BASE_URL=http://localhost:8080/api`):

```powershell
npm install
npm run dev
```

Production build:
```powershell
npm run build
```

---

## Troubleshooting

| Symptom | Cause | Fix |
|---|---|---|
| Frontend shows `"Unable to reach the CricketHub server. Start the backend (port 8080) and make sure MySQL is running, then refresh."` | Backend on port `8080` is not running or crashed on startup | Run `cd backend; .\mvnw.cmd spring-boot:run` (or use `"-Dspring-boot.run.profiles=h2"` if MySQL is not installed) and verify `http://localhost:8080/api/health` |
| Backend fails with `Access denied for user` or `Communications link failure` | MySQL 8 is stopped or `backend/.env` credentials do not match | Start the MySQL Windows service and check `DB_HOST`, `DB_PORT`, `DB_USERNAME`, and `DB_PASSWORD` in `backend/.env` |
| `mvn` command not found | Global Maven is not installed | Use the included Maven Wrapper: `.\mvnw.cmd` inside `backend/` |

---

## Project Structure

```text
crickethub/
├── backend/
│   ├── src/main/java/com/crickethub/
│   │   ├── config/        # SecurityConfig, CorsConfig, WebSocketConfig, WebMvcConfig, AdminDataSeeder
│   │   ├── controller/    # Auth, Teams, JoinRequests, Players, Matches, Squad/XI, Scoring, Rankings, Tournaments, Fixtures, Notifications, UserProfile, Uploads, Admin
│   │   ├── dto/
│   │   ├── entity/
│   │   ├── repository/
│   │   ├── security/      # JwtService, JwtAuthenticationFilter, LoginRateLimiter
│   │   └── service/
│   └── src/test/java/com/crickethub/
├── docs/
│   ├── CricketHub.postman_collection.json
│   └── TESTING.md
├── src/
│   ├── components/
│   ├── context/
│   ├── layouts/
│   ├── pages/
│   ├── services/api/
│   ├── styles/
│   └── utils/
├── .env.example
└── package.json
```
