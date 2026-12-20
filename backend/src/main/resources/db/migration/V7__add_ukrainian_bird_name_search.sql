ALTER TABLE birds
    DROP CONSTRAINT ck_birds_names_trimmed;

ALTER TABLE birds
    DROP CONSTRAINT uk_birds_name_ukr;

ALTER TABLE birds
    RENAME COLUMN name_ukr TO name_uk;

ALTER TABLE birds
    DROP COLUMN name_eng;

ALTER TABLE birds
    ADD COLUMN name_uk_normalized VARCHAR(100);

UPDATE birds
SET name_uk_normalized = LOWER(name_uk);

ALTER TABLE birds
    ALTER COLUMN name_uk_normalized SET NOT NULL;

ALTER TABLE birds
    ADD CONSTRAINT ck_birds_names_trimmed CHECK (
        name_uk = TRIM(name_uk)
        AND name_latin = TRIM(name_latin)
        AND name_latin_normalized = LOWER(name_latin)
        AND name_uk_normalized = LOWER(name_uk)
    );

ALTER TABLE birds
    ADD CONSTRAINT uk_birds_name_uk UNIQUE (name_uk);

CREATE INDEX ix_birds_name_uk_prefix
    ON birds (name_uk_normalized ${bird-name-pattern-ops});
