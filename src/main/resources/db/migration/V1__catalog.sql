CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE TABLE catalog_server (
    server_id uuid PRIMARY KEY,
    source text NOT NULL CHECK (source IN ('DEMO','REGISTRY','LOCAL')),
    name text NOT NULL,
    UNIQUE (source, name)
);

CREATE TABLE catalog_release (
    server_id uuid NOT NULL REFERENCES catalog_server,
    version text NOT NULL,
    updated_at timestamptz NOT NULL,
    status text NOT NULL CHECK (status IN ('ACTIVE','DEPRECATED','DELETED')),
    PRIMARY KEY (server_id, version)
);

-- A profile id cannot move to another server or release.
CREATE TABLE profile_owner (
    profile_id text PRIMARY KEY,
    server_id uuid NOT NULL,
    version text NOT NULL,
    UNIQUE (profile_id, server_id, version),
    FOREIGN KEY (server_id, version) REFERENCES catalog_release
);

CREATE TABLE profile_revision (
    profile_id text NOT NULL,
    server_id uuid NOT NULL,
    version text NOT NULL,
    observed_at timestamptz NOT NULL,
    payload jsonb NOT NULL,
    search_text text NOT NULL,
    PRIMARY KEY (profile_id, observed_at),
    FOREIGN KEY (profile_id, server_id, version) REFERENCES profile_owner (profile_id, server_id, version),
    CHECK (payload->>'id' = profile_id)
);
CREATE INDEX profile_join ON profile_revision(server_id,version,observed_at);
CREATE INDEX profile_terms ON profile_revision USING gin(search_text gin_trgm_ops);

-- This join is the single cutover point for search, comparison, instructions and local export.
CREATE VIEW visible_profile AS
SELECT s.server_id, s.source, s.name, r.version, r.updated_at, r.status, p.profile_id, p.payload, p.search_text
FROM catalog_server s JOIN catalog_release r USING(server_id)
JOIN profile_revision p ON p.server_id = r.server_id AND p.version = r.version AND p.observed_at = r.updated_at
WHERE r.status <> 'DELETED';

CREATE TABLE catalog_event (
    sequence_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    event_type text NOT NULL CHECK (event_type IN ('ReleaseChanged','ProfileChanged','ListingWithdrawn')),
    server_id uuid NOT NULL,
    version text NOT NULL,
    profile_id text,
    occurred_at timestamptz NOT NULL DEFAULT current_timestamp,
    FOREIGN KEY (server_id,version) REFERENCES catalog_release
);

CREATE TABLE registry_checkpoint (
    singleton boolean PRIMARY KEY DEFAULT true CHECK (singleton),
    completed_since timestamptz,
    started_at timestamptz,
    page_cursor text,
    last_success timestamptz,
    CHECK (page_cursor IS NULL OR started_at IS NOT NULL)
);
INSERT INTO registry_checkpoint(singleton) VALUES (true);
