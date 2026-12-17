-- Exercise E3, second release: deploy only when no instance older than the V4 release runs.
-- Old instances may have inserted rows without an author while V4 was rolling out.
UPDATE book SET created_by = 'unknown' WHERE created_by IS NULL;
UPDATE book SET last_modified_by = 'unknown' WHERE last_modified_by IS NULL;

ALTER TABLE book ALTER COLUMN created_by SET NOT NULL;
ALTER TABLE book ALTER COLUMN last_modified_by SET NOT NULL;
