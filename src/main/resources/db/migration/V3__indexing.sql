-- 산출물 인덱싱 상태 및 ID 인덱스 (연계 도우미의 정확 매칭, 감리관의 추적성 검증에 사용)

ALTER TABLE deliverables
    ADD COLUMN indexing_status varchar(10) NOT NULL DEFAULT 'PENDING',
    ADD COLUMN indexing_error  text,
    ADD COLUMN chunk_count     integer NOT NULL DEFAULT 0;

CREATE TABLE deliverable_id_occurrences (
    id             uuid PRIMARY KEY,
    deliverable_id uuid NOT NULL REFERENCES deliverables (id) ON DELETE CASCADE,
    team_id        uuid NOT NULL,
    project_id     uuid NOT NULL,
    id_type        varchar(20) NOT NULL,
    id_value       varchar(100) NOT NULL,
    snippet        text,
    chunk_index    integer NOT NULL,
    created_at     timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_id_occurrences_deliverable_id ON deliverable_id_occurrences (deliverable_id);
CREATE INDEX idx_id_occurrences_project_id_value ON deliverable_id_occurrences (project_id, id_value);
CREATE INDEX idx_id_occurrences_team_id_value ON deliverable_id_occurrences (team_id, id_value);
