CREATE TABLE teams
(
    id   BIGSERIAL PRIMARY KEY,
    code VARCHAR(30)  NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL
);

CREATE TABLE agents
(
    id               BIGSERIAL PRIMARY KEY,
    name             VARCHAR(150) NOT NULL,
    active           BOOLEAN      NOT NULL DEFAULT TRUE,
    team_id          BIGINT       NOT NULL,
    last_assigned_at TIMESTAMP WITH TIME ZONE,

    CONSTRAINT fk_agents_team
        FOREIGN KEY (team_id)
            REFERENCES teams (id)
);

CREATE TABLE attendances
(
    id            BIGSERIAL PRIMARY KEY,
    customer_name VARCHAR(150)             NOT NULL,
    subject       VARCHAR(30)              NOT NULL,
    description   TEXT,
    status        VARCHAR(30)              NOT NULL,
    team_id       BIGINT                   NOT NULL,
    agent_id      BIGINT,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL,
    assigned_at   TIMESTAMP WITH TIME ZONE,
    completed_at  TIMESTAMP WITH TIME ZONE,

    CONSTRAINT fk_attendances_team
        FOREIGN KEY (team_id)
            REFERENCES teams (id),

    CONSTRAINT fk_attendances_agent
        FOREIGN KEY (agent_id)
            REFERENCES agents (id),

    CONSTRAINT ck_attendances_subject
        CHECK (
            subject IN (
                        'CARD_PROBLEM',
                        'LOAN_APPLICATION',
                        'OTHER'
                )
            ),

    CONSTRAINT ck_attendances_status
        CHECK (
            status IN (
                       'WAITING',
                       'IN_PROGRESS',
                       'COMPLETED',
                       'CANCELLED'
                )
            )
);

CREATE INDEX idx_attendances_team_status_created_at
    ON attendances (team_id, status, created_at);

CREATE INDEX idx_attendances_agent_status
    ON attendances (agent_id, status);

INSERT INTO teams (code, name)
VALUES ('CARDS', 'Time Cartões'),
       ('LOANS', 'Time Empréstimos'),
       ('OTHERS', 'Time Outros Assuntos');