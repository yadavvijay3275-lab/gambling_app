# Database schema

JPA entities in `backend/src/main/java/com/gamble/model` define the current schema:

- `users`: profile, unique email and username, BCrypt password hash, virtual credit balance, refill timestamp, and account creation time.
- `game_history`: user reference, game name, bet amount, result, reward, and creation time.

Hibernate currently uses `ddl-auto=update` for application startup. SQL migrations are kept in `database/migrations`; the existing Supabase/PostgreSQL migration adds the server-controlled `next_refill_at` timestamp and schedules a refill for already-empty accounts. Review and apply migrations as appropriate before using a persistent production database.
