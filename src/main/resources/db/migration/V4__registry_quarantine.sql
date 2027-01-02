-- Retain only the newest unsupported marker per Registry identity, never the input payload.
CREATE TABLE registry_quarantine (
    name text NOT NULL,
    version text NOT NULL,
    updated_at timestamptz NOT NULL,
    PRIMARY KEY (name, version)
);

-- Equal timestamps fail closed. A strictly newer supported revision becomes visible again.
CREATE OR REPLACE VIEW visible_profile AS
SELECT s.server_id, s.source, s.name, r.version, r.updated_at, r.status, p.profile_id, p.payload, p.search_text
FROM catalog_server s JOIN catalog_release r USING(server_id)
JOIN profile_revision p ON p.server_id = r.server_id AND p.version = r.version AND p.observed_at = r.updated_at
WHERE r.status <> 'DELETED'
  AND NOT EXISTS (
      SELECT 1 FROM registry_quarantine q
      WHERE s.source = 'REGISTRY' AND q.name = s.name AND q.version = r.version
        AND q.updated_at >= r.updated_at
  );
