# CricketHub

**Your Cricket. Your Community.**

![React](https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4-6DB33F?logo=springboot&logoColor=white)
![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![TiDB / MySQL](https://img.shields.io/badge/Database-TiDB%20Cloud%20%2F%20MySQL-4479A1?logo=mysql&logoColor=white)

A full-stack cricket community, tournament, and real-time ball-by-ball scoring platform built for local clubs, captains, scorers, and fans.

- **Live Demo:** [https://srinath678-k.github.io/CricketHub/](https://srinath678-k.github.io/CricketHub/)

---

## Try It in 10 Seconds

1. Open [CricketHub Live Demo](https://srinath678-k.github.io/CricketHub/).
2. Click **Try Live Demo** in the hero, navbar, or login page — no signup required.
3. **Note on first load:** The backend runs on Render's free tier and sleeps after inactivity, so the very first request can take **~50 seconds** while the server wakes up (the app shows a waking-up banner and retries automatically).

---

## Screenshots

| Home & Live Center | Live Ball-by-Ball Scoring |
| --- | --- |
| ![Home](docs/screenshots/home.png) | ![Live Scoring](docs/screenshots/live-scoring.png) |

| Tournament Points Table & NRR | Match Scorecard |
| --- | --- |
| ![Points Table](docs/screenshots/points-table.png) | ![Scorecard](docs/screenshots/scorecard.png) |

---

## Key Features

- **Authentication & Role Access:** Email/password signup and login, email verification, password reset, BCrypt hashing, JWT (`HttpOnly` cookie + `Bearer` token), login/register rate limiting, and role-based permissions (`PLAYER`, `CAPTAIN`, `SCORER`, `ORGANIZER`, `ADMIN`).
- **Live Ball-by-Ball Scoring:** Record runs, boundaries, wides, no-balls (with free-hit tracking), byes, leg-byes, wickets with fielder attribution, strike rotation, undo, innings transitions, and real-time STOMP/SockJS updates.
- **Teams, Squads & Playing XI:** Create clubs, manage join requests, assign captains/vice-captains, and lock match-day Playing XIs and substitutes.
- **Tournaments & Standings:** Single/double round-robin and knockout fixture generation (including BYEs), automatic Net Run Rate (NRR) & points table calculation, and bracket advancement.
- **Player Statistics & Leaderboards:** Career batting, bowling, and fielding stats computed directly from persisted match deliveries, with format/tournament filters and performance charts.
- **Real-Time Notifications:** Persistent notifications (`MATCH_STARTED`, `WICKET`, `FOUR`, `SIX`, `OVER_COMPLETED`, `INNINGS_COMPLETED`, `MATCH_COMPLETED`) with WebSocket delivery and duplicate-event idempotency.

---

## Tech Stack & Deployment

- **Frontend:** React 19, Vite 6, React Router 7, Axios, `@stomp/stompjs`, `sockjs-client`, `lucide-react` — hosted on **GitHub Pages**.
- **Backend:** Java 21, Spring Boot 3.4, Spring Security (JWT), Spring Data JPA / Hibernate, WebSocket (STOMP + SockJS) — containerized with **Docker** and hosted on **Render**.
- **Database:** **TiDB Cloud** (MySQL-compatible) in production; MySQL 8 for local development; H2 (MySQL mode) for automated tests.

---

## Architecture

```mermaid
flowchart LR
    U["Browser / Mobile (React 19 + Vite on GitHub Pages)"] -->|HTTPS REST + JWT| B["Spring Boot 3.4 API (Docker on Render)"]
    U <-->|STOMP / SockJS WebSocket| B
    B -->|Spring Data JPA / HikariCP| D[("TiDB Cloud (MySQL-compatible)")]
```

---

## Local Setup

### 1. Database
Start MySQL 8.0+ on port `3306` (the `crickethub` schema is created automatically via `createDatabaseIfNotExist=true`), or run the backend with the embedded H2 profile (`-Dspring-boot.run.profiles=h2`).

### 2. Environment Variables
Copy `.env.example` to `.env` (root) and `backend/.env.example` to `backend/.env` without committing real secrets:
- **Frontend:** `VITE_API_BASE_URL`, `VITE_BASE_PATH`, `VITE_DEMO_EMAIL`, `VITE_DEMO_PASSWORD`
- **Backend:** `SERVER_PORT`, `SPRING_PROFILES_ACTIVE`, `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `CORS_ALLOWED_ORIGINS`, `APP_FRONTEND_URL`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `DEMO_USER_EMAIL`, `DEMO_USER_PASSWORD`, `DEMO_DATA_SEED`, `CRICKET_API_BASE_URL`, `CRICKET_API_KEY`, `CRICKET_API_CACHE_TTL_SECONDS`, `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM`, `REQUIRE_EMAIL_VERIFICATION`, `UPLOAD_DIR`

### 3. Run Backend & Frontend
```powershell
# Backend (dev profile)
cd backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--spring.profiles.active=dev"

# Backend test suite
cd backend
.\mvnw.cmd clean test

# Frontend (dev server)
npm ci
npm run dev

# Frontend production build
$env:VITE_BASE_PATH='/CricketHub/'
npm run build
```

---

## Known Limitations

- **Free-tier cold starts:** Render's free tier spins down idle instances, causing an initial ~50s delay on the first request.
- **Ephemeral file uploads:** On Render's free tier without a persistent disk, uploaded team logos and player avatars are lost on container restart; the UI falls back cleanly to team short codes and player initials.
- **In-memory rate limiting & caching:** Rate limiters and ranking caches are per-instance in memory and reset on restart.

---

## What I Learned

- 
- 
- 
- 
- 

---

## Author

**Srinath** — [GitHub](https://github.com/srinath678-k) · [LinkedIn](https://www.linkedin.com/in/srinath007)

