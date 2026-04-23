# GitPulse 360

GitPulse 360 is a production-oriented SaaS dashboard for engineering teams.
It centralizes Git activity, pull request performance, issue resolution, developer productivity, velocity, and workflow bottlenecks.

## Stack

- Backend: Spring Boot 3, Spring Security (JWT), Spring Data JPA, Flyway
- Frontend: React + Vite + React Query + Recharts
- Database: MySQL 8
- DevOps: Dockerfiles + docker-compose

## Core Features

- Login and signup with role selection (`DEVELOPER` or `MANAGER`)
- Sidebar-based SaaS app shell
- Dashboard with:
  - Total commits this month
  - Pull requests open and closed
  - Issues resolved this month
  - Velocity (commits/week)
  - Activity over time chart
  - Weekly statistics chart
  - Recent 15 work items
- Analytics page with:
  - Repository selector
  - Commit trends chart
  - Top contributors bar chart
  - PR statistics (open, merged, closed, avg review time)
- Settings page with:
  - GitHub personal access token integration
  - Link to generate GitHub token
  - Add token button
  - Manual repository sync
  - Recent synced repositories
  - "What happens next" instructions
  - Token creation guide
- Automatic repository sync (scheduled + on-demand)

## Backend Setup (Spring Boot)

1. Go to backend folder:

```bash
cd backend
```

2. Create env values (or set system env vars):

```bash
copy .env.example .env
```

3. Ensure MySQL is running and database exists:

- DB name: `gitpulse360`
- username: `root`
- password: `root`

4. Run backend:

```bash
mvn spring-boot:run
```

Backend API: `http://localhost:8080/api/v1`

## Frontend Setup (React)

1. Go to frontend folder:

```bash
cd frontend
```

2. Install dependencies:

```bash
npm install
```

3. Confirm env file:

```env
VITE_API_BASE_URL=http://localhost:8080/api/v1
```

4. Run frontend:

```bash
npm run dev
```

Frontend app: `http://localhost:5173`

## Docker Setup

From project root:

```bash
docker compose up --build
```

Services:

- Frontend: `http://localhost:5173`
- Backend: `http://localhost:8080`
- MySQL: `localhost:3306`

## API Overview

- Auth:
  - `POST /api/v1/auth/signup`
  - `POST /api/v1/auth/login`
  - `GET /api/v1/auth/me`
- Dashboard:
  - `GET /api/v1/dashboard`
- Analytics:
  - `GET /api/v1/analytics/repositories`
  - `GET /api/v1/analytics/repositories/{repositoryId}`
- Settings:
  - `POST /api/v1/settings/github-token`
  - `POST /api/v1/settings/sync`
  - `GET /api/v1/settings/synced-repositories`
  - `GET /api/v1/settings/what-happens-next`

## Notes

- Flyway initializes schema automatically on startup.
- JWT auth is stateless and required for all protected endpoints.
- For production, store GitHub tokens in encrypted secrets storage and use HTTPS-only cookies/token delivery strategy.
