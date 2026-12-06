-- Prevent accounts whose username or email differs only by letter case.
-- This migration intentionally does not alter or delete existing account rows.
-- If either index fails, inspect the corresponding GROUP BY query and resolve
-- duplicate identities explicitly before retrying the migration.
--
-- SELECT lower(username), count(*) FROM users GROUP BY lower(username) HAVING count(*) > 1;
-- SELECT lower(email), count(*) FROM users GROUP BY lower(email) HAVING count(*) > 1;

CREATE UNIQUE INDEX IF NOT EXISTS ux_users_username_lower
    ON users (lower(username));

CREATE UNIQUE INDEX IF NOT EXISTS ux_users_email_lower
    ON users (lower(email));
