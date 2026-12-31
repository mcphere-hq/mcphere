CREATE TABLE evidence_review (
    id uuid PRIMARY KEY,
    environment text NOT NULL,
    profile_id text NOT NULL REFERENCES profile_owner,
    revision_at timestamptz NOT NULL,
    candidate jsonb NOT NULL,
    state text NOT NULL CHECK (state IN ('PENDING','ACTIVE','REVOKED')),
    CHECK (candidate->>'environment' = environment AND candidate->'tested'->>'id' = profile_id)
);

CREATE UNIQUE INDEX one_active_review ON evidence_review(environment, profile_id, revision_at)
    WHERE state = 'ACTIVE';

CREATE TABLE review_event (
    sequence_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    review_id uuid NOT NULL REFERENCES evidence_review,
    actor text NOT NULL,
    action text NOT NULL CHECK (action IN ('SUBMIT','APPROVE','REVOKE')),
    reason text NOT NULL CHECK (length(trim(reason)) BETWEEN 1 AND 500),
    occurred_at timestamptz NOT NULL DEFAULT clock_timestamp()
);
CREATE INDEX events_by_review ON review_event(review_id, sequence_id);
