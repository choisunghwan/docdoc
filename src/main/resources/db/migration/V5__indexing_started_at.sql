-- 인덱싱 시작 시각을 별도로 기록한다. updated_at은 실제 값이 바뀔 때만 갱신되므로
-- (예: 이미 PENDING인 산출물을 다시 PENDING으로 마크할 때 값이 그대로면 UPDATE 자체가
-- 스킵됨), 화면에 "몇 초째 인덱싱 중"을 정확히 보여주려면 매번 명시적으로 갱신되는
-- 별도 컬럼이 필요하다.

ALTER TABLE deliverables
    ADD COLUMN indexing_started_at timestamptz;

UPDATE deliverables SET indexing_started_at = created_at WHERE indexing_started_at IS NULL;
