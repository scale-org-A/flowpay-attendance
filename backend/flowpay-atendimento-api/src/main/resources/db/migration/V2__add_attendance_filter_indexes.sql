CREATE INDEX idx_attendances_status_created_at
    ON attendances (status, created_at DESC);

CREATE INDEX idx_attendances_subject_created_at
    ON attendances (subject, created_at DESC);
