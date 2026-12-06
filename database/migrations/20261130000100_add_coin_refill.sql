-- Add the server-controlled deadline used for the virtual-credit refill.
-- Existing users are preserved; only already-empty accounts get a new waiting period.
ALTER TABLE users
    ADD COLUMN IF NOT EXISTS next_refill_at TIMESTAMPTZ NULL;

UPDATE users
SET next_refill_at = CURRENT_TIMESTAMP + INTERVAL '24 hours'
WHERE balance = 0 AND next_refill_at IS NULL;
