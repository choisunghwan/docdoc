-- 프로젝트 → 팀 → AI 비서 3계층 조직도 스키마

CREATE TABLE projects (
    id          uuid PRIMARY KEY,
    name        varchar(200) NOT NULL,
    description text,
    created_at  timestamptz NOT NULL DEFAULT now(),
    updated_at  timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE teams (
    id              uuid PRIMARY KEY,
    project_id      uuid NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    name            varchar(100) NOT NULL,
    icon            varchar(16),
    description     text,
    reference_scope varchar(20) NOT NULL DEFAULT 'TEAM_ONLY',
    sort_order      integer NOT NULL DEFAULT 0,
    created_at      timestamptz NOT NULL DEFAULT now(),
    updated_at      timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_teams_project_id ON teams (project_id);

CREATE TABLE agents (
    id                    uuid PRIMARY KEY,
    team_id               uuid NOT NULL REFERENCES teams (id) ON DELETE CASCADE,
    name                  varchar(100) NOT NULL,
    icon                  varchar(16),
    description           text,
    system_prompt         text,
    data_source_strategy  varchar(20) NOT NULL DEFAULT 'RAG_SEARCH',
    sort_order            integer NOT NULL DEFAULT 0,
    created_at            timestamptz NOT NULL DEFAULT now(),
    updated_at            timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_agents_team_id ON agents (team_id);

CREATE TABLE agent_suggested_questions (
    agent_id   uuid NOT NULL REFERENCES agents (id) ON DELETE CASCADE,
    sort_order integer NOT NULL,
    question   text NOT NULL,
    PRIMARY KEY (agent_id, sort_order)
);
