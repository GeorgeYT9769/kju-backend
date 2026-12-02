-- Back up the database before running this migration. Run once against the existing Kju schema.
-- Historical tickets are renumbered uniquely per branch, ordered by creation time.
-- Check that no two services use the same prefix before running this script.
-- SELECT prefix, COUNT(*) FROM services GROUP BY prefix HAVING COUNT(*) > 1;

ALTER TABLE services
    ADD UNIQUE KEY unique_service_prefix (prefix);

ALTER TABLE branches
    ADD COLUMN last_ticket_number BIGINT UNSIGNED NOT NULL DEFAULT 0;

ALTER TABLE tickets
    ADD COLUMN called_at TIMESTAMP NULL DEFAULT NULL;

UPDATE tickets
SET called_at = created_at
WHERE desk_id IS NOT NULL;

ALTER TABLE tickets
    DROP INDEX unique_session_ticket,
    MODIFY COLUMN ticket_number BIGINT UNSIGNED NOT NULL;

CREATE TEMPORARY TABLE ticket_number_migration AS
SELECT id, ROW_NUMBER() OVER (PARTITION BY branch_id ORDER BY created_at, id) AS new_ticket_number
FROM tickets;

UPDATE tickets t
JOIN ticket_number_migration m ON m.id = t.id
SET t.ticket_number = m.new_ticket_number;

DROP TEMPORARY TABLE ticket_number_migration;

UPDATE branches b
SET b.last_ticket_number = (
    SELECT COALESCE(MAX(t.ticket_number), 0)
    FROM tickets t
    WHERE t.branch_id = b.id
);

ALTER TABLE tickets
    ADD UNIQUE KEY unique_branch_ticket (branch_id, ticket_number),
    DROP INDEX idx_active_queue,
    ADD INDEX idx_active_queue (branch_id, done, called_at, created_at);