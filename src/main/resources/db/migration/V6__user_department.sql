-- 사용자의 소속 부서(팀명). 회원가입 시 선택하며, 프로젝트마다 새로 생성되는 팀이라도
-- 이름이 같으면(예: "사업관리팀") 그 팀의 산출물을 관리할 수 있다. 관리자(ADMIN)는
-- department와 무관하게 모든 팀을 관리할 수 있다.

ALTER TABLE users
    ADD COLUMN department varchar(100);
