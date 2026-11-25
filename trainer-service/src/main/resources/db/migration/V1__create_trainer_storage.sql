CREATE TABLE trainer (
    id      UUID PRIMARY KEY,
    version BIGINT NOT NULL
);

CREATE TABLE pokemon (
    id                  UUID PRIMARY KEY,
    species_id          INTEGER      NOT NULL,
    species_name        VARCHAR(100) NOT NULL,
    nature              VARCHAR(20)  NOT NULL,
    gender              VARCHAR(20)  NOT NULL,
    shiny               BOOLEAN      NOT NULL,
    iv_hp               INTEGER      NOT NULL,
    iv_attack           INTEGER      NOT NULL,
    iv_defense          INTEGER      NOT NULL,
    iv_special_attack   INTEGER      NOT NULL,
    iv_special_defense  INTEGER      NOT NULL,
    iv_speed            INTEGER      NOT NULL,
    ev_hp               INTEGER      NOT NULL,
    ev_attack           INTEGER      NOT NULL,
    ev_defense          INTEGER      NOT NULL,
    ev_special_attack   INTEGER      NOT NULL,
    ev_special_defense  INTEGER      NOT NULL,
    ev_speed            INTEGER      NOT NULL,
    ability_slot        INTEGER      NOT NULL,
    ability_name        VARCHAR(100) NOT NULL,
    ability_hidden      BOOLEAN      NOT NULL,
    level               INTEGER      NOT NULL,
    moves               TEXT[]       NOT NULL,
    held_item           VARCHAR(100),
    original_trainer_id UUID         NOT NULL,
    pokeball            VARCHAR(100) NOT NULL,
    captured_at         TIMESTAMPTZ  NOT NULL,
    initial_level       INTEGER      NOT NULL,
    origin_location     VARCHAR(100) NOT NULL
);

CREATE TABLE storage (
    pokemon_id UUID PRIMARY KEY REFERENCES pokemon (id),
    trainer_id UUID        NOT NULL REFERENCES trainer (id),
    location   VARCHAR(4)  NOT NULL CHECK (location IN ('TEAM', 'BOX')),
    slot       INTEGER CHECK (slot > 0),
    placed_at  TIMESTAMPTZ NOT NULL DEFAULT clock_timestamp(),
    CONSTRAINT uq_storage_team_slot UNIQUE (trainer_id, slot),
    CONSTRAINT ck_storage_slot_only_in_team CHECK ((location = 'TEAM') = (slot IS NOT NULL))
);

CREATE INDEX ix_storage_trainer_location ON storage (trainer_id, location, placed_at);
