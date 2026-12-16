-- Nullable on purpose: existing rows have no publisher, and instances still
-- running the previous release insert books without one.
ALTER TABLE book
    ADD COLUMN publisher varchar(255);
