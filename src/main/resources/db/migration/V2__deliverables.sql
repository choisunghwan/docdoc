-- 산출물(업로드된 문서) 저장 테이블

CREATE TABLE deliverables (
    id                 uuid PRIMARY KEY,
    project_id         uuid NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    team_id            uuid NOT NULL REFERENCES teams (id) ON DELETE CASCADE,
    original_filename  varchar(500) NOT NULL,
    file_type          varchar(10) NOT NULL,
    stored_path        varchar(1000) NOT NULL,
    file_size_bytes    bigint NOT NULL,
    extraction_status  varchar(10) NOT NULL,
    extraction_error   text,
    extracted_text     text,
    created_at         timestamptz NOT NULL DEFAULT now(),
    updated_at         timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_deliverables_project_id ON deliverables (project_id);
CREATE INDEX idx_deliverables_team_id ON deliverables (team_id);
