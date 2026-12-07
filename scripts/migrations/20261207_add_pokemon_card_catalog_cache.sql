CREATE TABLE IF NOT EXISTS pokemon_card_catalog_cache (
    id bigint PRIMARY KEY,
    cards_json text NOT NULL,
    cached_at timestamp NOT NULL
);
