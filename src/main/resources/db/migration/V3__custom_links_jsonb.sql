ALTER TABLE countdown ALTER COLUMN custom_links TYPE JSONB USING custom_links::JSONB;
