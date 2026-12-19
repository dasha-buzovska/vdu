ALTER TABLE teams
    ADD COLUMN name_normalized VARCHAR(255);

UPDATE teams
SET name = TRIM(name),
    name_normalized = LOWER(TRIM(name));

ALTER TABLE teams
    ALTER COLUMN name_normalized SET NOT NULL;

ALTER TABLE teams
    ADD CONSTRAINT ck_teams_name_normalized
        CHECK (name = TRIM(name) AND name_normalized = LOWER(name));

ALTER TABLE teams
    ADD CONSTRAINT uk_teams_name_lower UNIQUE (name_normalized);
