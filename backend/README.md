# Backend

The backend is the Spring Boot REST API. Its controllers expose authentication, user balance/refill, games, and game history endpoints under `/api`. Services enforce account ownership and game rules; Spring Data JPA persists users and history. Authentication uses an HTTP session cookie.

## Development

Prerequisites: Java 17 and Maven.

```sh
mvn spring-boot:run
```

Run that command from `backend/`. The API listens on `http://localhost:8080`. The ignored `application-local.properties` selects file-backed H2 at `backend/data/felt_table`; registered accounts, credit balances, and history survive backend restarts. The database files are ignored by Git.

For PostgreSQL, configure `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and optionally `DB_DRIVER` from `.env.example`, or configure the ignored `application-local.properties.example` values locally. Spring Boot updates the JPA schema at startup.

The database migration `database/migrations/20261206000100_enforce_case_insensitive_identity.sql` adds case-insensitive unique indexes for usernames and emails. Apply it to PostgreSQL before deploying the updated backend. It does not delete or rewrite accounts; it reports an error if case-only duplicates already exist so they can be reviewed explicitly.

Older accounts whose password was stored as plain text can still sign in once; a successful login immediately replaces that value with a BCrypt hash. New registrations always store BCrypt hashes.

## Frontend access and CORS

Set `CORS_ALLOWED_ORIGINS` to comma-separated exact frontend origins (defaults to both local loopback origins on port 5173). CORS allows credentials because login state is held in an HttpSession cookie. Configure HTTPS, `SESSION_COOKIE_SECURE=true`, and `SESSION_COOKIE_SAME_SITE=none` when the deployed frontend and API are cross-site.

## Build

```sh
mvn package
java -jar target/the-felt-table-0.0.1-SNAPSHOT.jar
```

The packaged backend no longer contains or serves frontend files. Deploy the API and static frontend separately.
