-- 회원가입/로그인 사용자 테이블. 맨 처음 가입하는 사용자가 ADMIN, 이후는 USER (애플리케이션에서 처리).

CREATE TABLE users (
    id            uuid PRIMARY KEY,
    email         varchar(200) NOT NULL UNIQUE,
    password_hash varchar(200) NOT NULL,
    role          varchar(10) NOT NULL DEFAULT 'USER',
    created_at    timestamptz NOT NULL DEFAULT now(),
    updated_at    timestamptz NOT NULL DEFAULT now()
);

ALTER TABLE deliverables
    ADD COLUMN uploaded_by uuid REFERENCES users (id) ON DELETE SET NULL;
