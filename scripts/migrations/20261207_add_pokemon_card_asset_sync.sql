CREATE TABLE IF NOT EXISTS pokemon_card_asset (
    card_id varchar(100) PRIMARY KEY,
    source_url varchar(1000) NOT NULL,
    image_url varchar(1000) NOT NULL,
    synced_at timestamp NOT NULL
);

CREATE TABLE IF NOT EXISTS pokemon_card_image_sync_run (
    id bigint PRIMARY KEY,
    status varchar(20) NOT NULL,
    processed_count integer NOT NULL DEFAULT 0,
    total_count integer NOT NULL DEFAULT 0,
    failed_count integer NOT NULL DEFAULT 0,
    started_at timestamp NOT NULL,
    completed_at timestamp,
    message varchar(1024)
);

CREATE SEQUENCE IF NOT EXISTS pokemon_card_image_sync_run_seq START WITH 1 INCREMENT BY 1;
