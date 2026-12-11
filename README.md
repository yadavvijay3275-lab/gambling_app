# The Felt Table

The Felt Table is a college project demonstrating a full-stack web application. It has a separately served vanilla HTML/CSS/JavaScript frontend and a Spring Boot REST API backend. Games use virtual demo credits only; the project does not support real-money gambling, deposits, withdrawals, payments, or cash prizes.

## Project layout

- `frontend/` contains the standalone web app and its Node.js development/build scripts.
- `backend/` contains the Spring Boot API, persistence layer, tests, and Maven build.
- `database/` contains database migrations and schema documentation.
- `docs/` contains the product brief and architecture notes.

## Run locally

Prerequisites: Java 17, Maven, Node.js, and npm.

In one terminal, start the backend:

```powershell
cd backend
mvn spring-boot:run
```

In another terminal, start the frontend:

```powershell
cd frontend
npm run dev
```

Open `http://127.0.0.1:5173/login.html` or `http://127.0.0.1:5173/register.html`. The backend listens on `http://localhost:8080` and connects to PostgreSQL using `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `DB_DRIVER` environment variables so accounts, balances, and history persist across backend restarts. Keep credentials out of tracked files.

## Configuration

Set `VITE_API_BASE_URL` in the environment when building the frontend if the backend is not at `http://localhost:8080`. Set `CORS_ALLOWED_ORIGINS` in the backend to a comma-separated list of exact frontend origins when hosting the two services separately. Keep credentials out of tracked files. For a separately hosted production app, configure HTTPS and secure cross-site session cookies as required by the hosting domains.

Backend database connection variables are documented in `backend/.env.example` and `backend/README.md`. Frontend and backend can be built and deployed independently.

## Features

- Account registration and login backed by a server-side HTTP session.
- Virtual credit balance and scheduled credit refill display.
- Slot Machine, Guess the Number, and Three Cups games; outcomes and balance updates are decided by the backend.
- Per-account game history.

See [docs/PROJECT_STRUCTURE.md](docs/PROJECT_STRUCTURE.md) for the component map and [backend/README.md](backend/README.md) and [frontend/README.md](frontend/README.md) for service-specific commands.
