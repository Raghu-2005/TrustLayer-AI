CREATE TABLE verification_requests (
    id             UUID PRIMARY KEY,
    owner_id       UUID NOT NULL,
    org_id         UUID,
    raw_text       TEXT NOT NULL,
    source_model   VARCHAR(100),
    status         VARCHAR(32) NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL,
    completed_at   TIMESTAMPTZ,
    failure_reason TEXT
);

CREATE INDEX idx_verification_requests_owner ON verification_requests (owner_id);
CREATE INDEX idx_verification_requests_org ON verification_requests (org_id);

CREATE TABLE claims (
    id               UUID PRIMARY KEY,
    request_id       UUID NOT NULL REFERENCES verification_requests(id) ON DELETE CASCADE,
    text             TEXT NOT NULL,
    category         VARCHAR(50),
    certainty_weight NUMERIC NOT NULL DEFAULT 1.0,
    position         INT NOT NULL
);

CREATE INDEX idx_claims_request ON claims (request_id);

CREATE TABLE verification_reports (
    request_id         UUID PRIMARY KEY REFERENCES verification_requests(id) ON DELETE CASCADE,
    trust_score        NUMERIC NOT NULL,
    claim_results_json TEXT NOT NULL,
    explanation        TEXT NOT NULL,
    computed_at        TIMESTAMPTZ NOT NULL
);
