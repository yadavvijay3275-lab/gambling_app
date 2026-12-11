# Deployment guide (Vercel + Render + Neon PostgreSQL)

This guide covers hosting The Felt Table's existing static frontend on Vercel, Java 17 Spring Boot API on Render (Docker), and PostgreSQL database on Neon. It does not change game behavior, frontend pages, API behavior, or database entities. PostgreSQL is the sole database technology.

## Current database startup safety gate

`backend/src/main/resources/application.properties` currently sets `spring.jpa.hibernate.ddl-auto=update`. Starting the backend can create or update database schema automatically. **Do not connect or start the backend against any database until the schema behavior has been explicitly reviewed and approved.** This applies to staging as well as production.

This hosting preparation does not override that setting. A possible later environment override is `SPRING_JPA_HIBERNATE_DDL_AUTO=validate`, which checks schema compatibility without applying schema updates but fails startup if the schema does not match. `none` disables Hibernate schema management but does not make a database with missing tables usable. Selecting and applying an override, and any schema preparation, require approval before database-connected startup. No database has been initialized or connected as part of this preparation.

## Hosting resources (Free Tier)

Use separate databases/resources for local development, staging, and production:

- **Frontend:** Vercel Free (`Hobby` — non-commercial personal projects).
- **Backend:** Render Free Docker Web Service.
- **Database:** Neon Free PostgreSQL (separate local and production Neon projects/databases).

Create a completely new Neon database for each environment. Keep production data sources disconnected until their target and data-preservation plan have been explicitly approved. Keep Neon and Render in nearby regions where possible.

## Backend Docker Web Service

The Dockerfile is `backend/Dockerfile`; leave Render's **Root Directory** blank (repository root), set **Docker Build Context Directory** to `backend`, and set **Dockerfile Path** to `backend/Dockerfile`. The build uses Maven with Java 17 and packages the existing Spring Boot project. Tests are skipped in the container build so this hosting build does not launch test database contexts. No local Maven settings, local database files, or ignored local properties are included in the Docker build context.

The container start command passes Render's runtime `PORT` to Spring Boot as `server.port` (with 10000 as a local fallback). No `PORT` value needs to be hard-coded in Render. The app binds through Spring Boot's embedded web server.

### Backend environment variables

Set these in the Render backend service's Environment page:

| Name | Value / use |
| --- | --- |
| `DB_URL` | Neon JDBC URL: `jdbc:postgresql://<neon-host>:5432/<database-name>?sslmode=require` |
| `DB_USERNAME` | Role/username from the environment-specific Neon database |
| `DB_PASSWORD` | Password from that database; store as a secret |
| `DB_DRIVER` | `org.postgresql.Driver` |
| `CORS_ALLOWED_ORIGINS` | Exact Vercel frontend origin, e.g. `https://<your-app>.vercel.app` |
| `SESSION_COOKIE_SECURE` | `true` for HTTPS |
| `SESSION_COOKIE_SAME_SITE` | `none` for separate `*.vercel.app` / `*.onrender.com` hosts (requires `SESSION_COOKIE_SECURE=true`); use `lax` when frontend and API share the same registrable custom domain |

Optional values supported by the current properties are `DB_POOL_MAX_SIZE` (default `3`), `DB_POOL_MIN_IDLE` (default `1`), `SESSION_TIMEOUT` (default `30d`), and `SESSION_COOKIE_MAX_AGE` (default `30d`). The application also accepts optional `SUPABASE_URL`, `SUPABASE_PUBLISHABLE_KEY`, and `SUPABASE_SECRET_KEY`; they are not required for Neon PostgreSQL.

Neon's `postgresql://...` URI must be converted to JDBC form (`jdbc:postgresql://...` with `?sslmode=require`), with username and password placed in `DB_USERNAME` and `DB_PASSWORD`.

`PORT` is supplied by Render and passed by the Docker entrypoint as `-Dserver.port="${PORT:-10000}"`, which takes precedence over Spring Boot's `SERVER_PORT` environment variable (so `SERVER_PORT` does not need to be set).

## Frontend on Vercel

The frontend already has the required static build configuration; no frontend source or UI changes are needed.

- Root directory: `frontend`
- Build command: `npm run build`
- Output directory: `dist`
- Build environment variable: `VITE_API_BASE_URL=https://<matching-backend>.onrender.com` (no trailing slash)

`frontend/build.mjs` inserts `VITE_API_BASE_URL` into the generated HTML. The existing browser API helper uses that value and sends requests with `credentials: 'include'`.

Set the backend's `CORS_ALLOWED_ORIGINS` to the exact deployed Vercel origin. Do not use `*`: credentialed CORS requires a specific allowed origin. For HTTPS, set `SESSION_COOKIE_SECURE=true`. Because `vercel.app` and `onrender.com` are cross-site (on the Public Suffix List), separate `*.vercel.app` frontend and `*.onrender.com` backend hosts require `SESSION_COOKIE_SAME_SITE=none` together with `SESSION_COOKIE_SECURE=true`; `lax` is appropriate when the frontend and API share the same registrable custom domain. Browser third-party cookie restrictions may still affect cross-site sessions.

## Health checks

The current backend has no unauthenticated HTTP health endpoint. `/api/auth/me` is not suitable because an unauthenticated request returns 401. Use Render's default TCP health check for this preparation. An HTTP health check would require a successful 2xx/3xx endpoint; adding one or adding Actuator requires a separate application-source change and approval. No health endpoint was added.

## Safe deployment sequence

1. Review this guide and approve the hosting files.
2. Create separate Neon PostgreSQL databases (local/staging and production) and configure Render and Vercel projects. Do not share local and production databases.
3. Resolve the `ddl-auto=update` startup risk and decide how the staging schema will be made available. Obtain explicit approval before changing Hibernate schema behavior or creating/updating schema, and review the SQL scripts in `database/migrations/` (including `20261206000100_enforce_case_insensitive_identity.sql`) during that explicitly approved schema preparation.
4. Configure database credentials, CORS origin, secure cookie settings, and the frontend API URL as listed above.
5. Only after the database/schema gate is approved, deploy the backend to Render and frontend to Vercel.
6. Verify registration, login/logout, session persistence, balance display, each existing game, refill behavior, and history. Do not use real-money features; the application uses virtual demo credits.
7. Review the staging result and logs. Before production, separately approve the production database target and data-preservation plan. Keep all existing databases disconnected until that approval.
8. Configure and deploy production with production-only Neon credentials. Do not run SQL migrations or permit schema updates without explicit approval.

This preparation does not deploy, run migrations, or alter game logic.
