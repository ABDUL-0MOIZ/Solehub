CREATE TABLE admin_audit_entries (
    id UUID PRIMARY KEY,
    actor_email VARCHAR(320) NOT NULL,
    action VARCHAR(80) NOT NULL,
    target_user_id VARCHAR(100) NOT NULL,
    previous_role VARCHAR(20),
    new_role VARCHAR(20) NOT NULL,
    outcome VARCHAR(20) NOT NULL,
    failure_reason VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL,
    completed_at TIMESTAMPTZ
);
CREATE INDEX ix_admin_audit_created ON admin_audit_entries(created_at DESC);
