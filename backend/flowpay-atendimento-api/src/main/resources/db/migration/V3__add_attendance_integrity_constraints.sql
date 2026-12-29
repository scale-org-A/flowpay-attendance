ALTER TABLE attendances
    ADD CONSTRAINT ck_attendances_assigned_after_created
        CHECK (assigned_at IS NULL OR assigned_at >= created_at),
    ADD CONSTRAINT ck_attendances_completed_after_assigned
        CHECK (
            completed_at IS NULL
            OR (assigned_at IS NOT NULL AND completed_at >= assigned_at)
        ),
    ADD CONSTRAINT ck_attendances_waiting_state
        CHECK (
            status <> 'WAITING'
            OR (agent_id IS NULL AND assigned_at IS NULL AND completed_at IS NULL)
        ),
    ADD CONSTRAINT ck_attendances_in_progress_state
        CHECK (
            status <> 'IN_PROGRESS'
            OR (agent_id IS NOT NULL AND assigned_at IS NOT NULL AND completed_at IS NULL)
        ),
    ADD CONSTRAINT ck_attendances_completed_state
        CHECK (
            status <> 'COMPLETED'
            OR (agent_id IS NOT NULL AND assigned_at IS NOT NULL AND completed_at IS NOT NULL)
        );

CREATE INDEX idx_agents_team_active
    ON agents (team_id, active);
