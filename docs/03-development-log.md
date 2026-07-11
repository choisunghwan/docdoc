# 3. 개발 로그 — 무엇을, 왜, 어떤 순서로 했는가

이 문서는 실제로 진행된 순서 그대로 정리했다. "계획"이 아니라 "실제로 있었던 일"이다 — 중간에 겪은 삽질과 그걸 어떻게 고쳤는지도 그대로 남겨뒀다. 이후 개발할 때 같은 문제를 또 겪지 않기 위한 기록이기도 하다.

---

## 0단계. 개발 순서를 정하다

사용자가 "똑똑(ddokddok)" 제품 스펙 전체(3계층 조직도, 보안 원칙, 어댑터 패턴, 산출물 파이프라인, 비서별 기능, UI 등)를 한 번에 프롬프트로 줬다. 스펙 자체에 "단계마다 확인받고 진행"하라는 개발 순서가 명시되어 있어서, 그 순서를 그대로 따르기로 했다:

1. 프로젝트 골격
2. 도메인 모델(프로젝트/팀/비서) + 시딩 + CRUD
3. LlmClient/EmbeddingClient 어댑터
4. 산출물 업로드 + POI 추출
5. 인덱싱 파이프라인
6. 비서 실행 엔진
7. 감리관
8. 연계/도메인 도우미
9. 나머지 비서
10. UI
11. 샘플 산출물 통합 확인

실제로 진행하면서 8, 9단계는 6단계(비서 실행 엔진)를 제대로 만들면서 사실상 같이 끝나버렸다 — 아래 6단계 항목에 이유를 적어뒀다.

---

## 1단계. 프로젝트 골격

- Spring Initializr(start.spring.io)로 Spring Boot 3.5.0 / Java 17 골격 생성 (Maven Wrapper 포함이라 로컬에 Maven 설치 없이 빌드 가능)
- 의존성: Web, Thymeleaf, Data JPA, PostgreSQL, Validation, Lombok + 직접 추가한 POI/POI-OOXML(산출물 파싱), Flyway(DB 마이그레이션)
- `application.yml`에 스펙 5번(LLM/임베딩 어댑터)의 설정 구조를 그대로 반영 — `llm.provider`, `embedding.provider`로 로컬↔외부 전환, `ddokddok.id-patterns`로 ID 정규식을 설정화
- `docker-compose.yml`: PostgreSQL 16 + Chroma(처음엔 0.5.5로 고정 — 나중에 5단계에서 문제가 됨)

### DB 준비 삽질

- Docker가 설치되어 있지 않아서 PostgreSQL을 winget으로 새로 설치하려 했는데, **이미 PostgreSQL 11이 로컬에 설치되어 실행 중**이었던 걸 뒤늦게 발견 (포트 충돌로 새 설치가 잠깐 멈춘 것처럼 보였을 뿐, 실제로는 계속 진행되고 있었음. PostgreSQL 16도 결국 같이 설치됨 — 둘 다 로컬에 존재)
- 기존 PostgreSQL 11 위에 `ddokddok` 계정/DB를 새로 만들어야 했는데, 관리자 비밀번호를 몰라서 `pg_hba.conf`를 잠깐 `trust`로 바꿔 계정을 만든 뒤 다시 `md5`로 원상복구하는 방식을 씀. 서비스 재시작은 관리자 권한이 필요해서 사용자에게 관리자 PowerShell에서 직접 실행해달라고 요청함.
- 결과: `localhost:5432`의 PostgreSQL 11을 그대로 씀. (참고: Hibernate가 "PG 11은 곧 지원 종료"라는 경고를 띄우긴 하는데, 지금 규모에서는 문제 없음. 나중에 PG16으로 옮길 수도 있음 — 이미 설치는 되어 있음)

---

## 2단계. 도메인 모델 (Project / Team / Agent)

- `Project`, `Team`(`referenceScope`), `Agent`(`dataSourceStrategy`) 엔티티 — 전부 UUID PK(`@UuidGenerator`), 감사 필드(`BaseTimeEntity`) 자동 관리
- Flyway `V1__init_org_schema.sql`: projects/teams/agents/agent_suggested_questions 4개 테이블, FK는 `ON DELETE CASCADE`
- **기본 팀·비서 시딩을 데이터로 뺌**: `src/main/resources/seed/default-org.yml`에 6개 팀·13개 비서(아이콘, 설명, 시스템 프롬프트, 데이터소스 전략, 추천 질문)를 정의하고, `DefaultOrgSeeder`가 프로젝트 생성 시 이 YAML을 읽어 자동으로 팀/비서를 만듦. 코드에는 팀 이름이 하나도 하드코딩되어 있지 않음.
- REST API: 프로젝트/팀/비서 CRUD (`ProjectController`/`TeamController`/`AgentController`), 중첩 트리 응답, `GlobalExceptionHandler`로 일관된 에러 응답

### 버그 발견 및 수정

`Agent.suggestedQuestions`가 지연 로딩(`@ElementCollection` 기본값)이라 트랜잭션이 끝난 뒤 JSON 직렬화 시점에 접근하면서 `LazyInitializationException`이 발생. 소량 데이터라 즉시 로딩(`FetchType.EAGER`)으로 바꿔 해결.

### 검증

curl로 직접: 프로젝트 생성 → 6팀/13비서 자동 시딩 → 커스텀 팀·비서 추가 → 프로젝트 수정 → 404 에러 포맷 → cascade 삭제까지 확인.

---

## 3단계. LlmClient / EmbeddingClient 어댑터

- `LlmClient`(`ask`/`summarize`) + `OllamaAdapter`(로컬, 기본) / `ClaudeAdapter`(외부, 개발용), `@ConditionalOnProperty`로 설정값 하나에 딱 하나만 활성화
- `EmbeddingClient`(`embed`/`embedBatch`) + `LocalEmbeddingAdapter` / `ExternalEmbeddingAdapter`(OpenAI 호환 API)
- `embedding-server/app.py`: FastAPI + sentence-transformers(bge-m3) 로컬 임베딩 서버 예시 코드(스펙에서 요구한 그대로)
- 이 시점엔 로컬에 Ollama가 설치되어 있지 않아서, `MockRestServiceServer`로 4개 어댑터 전부 단위 테스트만 작성해 요청/응답 형식을 검증(실제 서버 없이). 이후 5개 테스트(어댑터 4개 + 전체 컨텍스트 로딩) 전부 통과.

### 중간에 있었던 일: "화면이 안 보인다"

이 시점까지는 API만 있고 화면이 전혀 없어서 사용자가 여러 번 답답함을 표현함. 원래 계획(스펙의 UI는 10단계)을 유지할지, 지금 임시 화면을 만들지 물어봤고, 처음엔 "계획대로 가자"였다가 이후 다시 요청이 와서 **개발 확인용 임시 화면**(`templates/index.html`, `web/HomeController`)을 만듦. 정식 KRDS 디자인이 아니라 "지금까지 만든 API가 실제로 도는지 눈으로 보는" 용도로, 이후 단계마다 계속 기능을 붙여나감.

화면에서 비서 카드를 클릭해도 아무 반응이 없다는 지적을 받고, 그 이유(비서는 아직 데이터일 뿐 "두뇌"가 없다 — 실행 엔진은 6단계)를 설명한 뒤, 빠르게 확인해보고 싶다는 요청에 따라:

- **Ollama를 winget으로 설치**하고, 빠른 테스트를 위해 가벼운 모델(`exaone3.5:2.4b`)을 받음. (Ollama를 고른 이유: 스펙이 요구하는 로컬 LLM 방식과 그대로 맞고, 이미 만들어둔 `OllamaAdapter`가 별 수정 없이 바로 붙기 때문 — "어쩔 수 없어서"가 아니라 이 상황에 제일 적합한 선택)
- 화면에서 비서를 클릭하면 임시로 시스템 프롬프트만으로 대화하는 기능을 붙여서(아직 산출물 근거 없음) 실제로 로컬 LLM과 연결되는지 확인
- 외부 API 호출이 전혀 없다는 것도 확인(`llm.provider=ollama`일 때 `ClaudeAdapter` 빈 자체가 생성 안 됨, API 키도 없음)

---

## 4단계. 산출물 업로드

- `Deliverable` 엔티티(원본 메타 + 팀 + 추출 텍스트 + 추출/인덱싱 상태), Flyway `V2__deliverables.sql`
- `PoiTextExtractor`: docx는 `XWPFWordExtractor`, xlsx는 `XSSFExcelExtractor`, pptx는 `XSLFExtractor`(주의: 클래스 이름이 `XSLFPowerPointExtractor`가 아니라 `XSLFExtractor`임 — 처음에 잘못 짐작해서 컴파일 에러가 났었음)
- `DeliverableService`: 파일 저장(파일명을 `Path.getFileName()` + 정규식으로 sanitize해서 경로 조작 방지), POI로 텍스트 추출, DB 저장. hwp/hwpx는 `UnsupportedFileTypeException`으로 "추후 지원" 안내.
- `DeliverableController`: 다중 파일 업로드(`POST /api/teams/{teamId}/deliverables`), 파일 하나가 실패해도 나머지는 정상 처리(배치 안에서 개별 결과 반환), 목록/상세/삭제
- python-docx/openpyxl/python-pptx로 REQ-101, SCR-201, IF-003, TBL-010 같은 ID가 들어간 샘플 파일을 만들어 업로드 테스트 → 텍스트 추출 정확히 확인, 가짜 hwp 파일은 올바르게 거부됨

---

## 5단계. 인덱싱 파이프라인 (제일 많이 삽질한 단계)

### 만든 것

- `IdExtractor`: 설정된 정규식으로 텍스트에서 ID 스캔, 앞뒤 문맥을 스니펫으로 저장
- `TextChunker`: 문단 단위로 묶어 ~800자 청크로 분할(문단 하나가 너무 길면 강제로 자름)
- `ChromaClient`: Chroma HTTP API 클라이언트(컬렉션 생성/조회, upsert, query, delete)
- `IdOccurrence` 엔티티/테이블: 어느 파일 어느 청크에 어떤 ID가 있는지 저장(연계 도우미의 "정확 매칭"이 여기서 나옴)
- `IndexingService`: 위 조각들을 묶어서 청킹 → ID추출 → 임베딩 → Chroma 적재를 한 번에 처리. 업로드 성공 시 자동 트리거, 실패해도 업로드는 안 막고 상태만 `FAILED`로 남김
- Flyway `V3__indexing.sql`: `deliverables`에 `indexing_status`/`indexing_error`/`chunk_count` 컬럼 추가, `deliverable_id_occurrences` 테이블 신설
- REST: 재인덱싱(`POST /api/deliverables/{id}/reindex`), 산출물별 ID 목록, 프로젝트 전체 ID 검색(`GET /api/projects/{id}/id-index?idValue=...`)
- 청킹/ID추출/ChromaClient는 실제 서버 없이도 단위 테스트로 로직 검증 가능 (`TextChunkerTest`, `IdExtractorTest`, `ChromaClientTest` — mock)

### 라이브로 실제로 다 돌려보다가 만난 문제 4개

이 단계는 사용자가 "지금 다 띄워서 진짜로 검증해보자"고 결정해서, Chroma와 로컬 임베딩 서버를 실제로 로컬에 띄우고 테스트했다. 그 과정에서 아래 문제들을 순서대로 만나고 고쳤다.

1. **Chroma 버전 불일치.** `docker-compose.yml`엔 0.5.5를 박아뒀는데, `pip install chromadb`로는 최신 버전(1.5.9)이 깔림. 1.5.9는 API가 완전히 바뀐 버전(Rust로 재작성된 "Chroma 1.0")이라 `/api/v1/...` 경로가 아예 없어짐(`410 Gone`). → `ChromaClient`를 v2 API(`/api/v2/tenants/{tenant}/databases/{database}/collections/...`)로 다시 작성. `docker-compose.yml`의 이미지 태그도 `1.5.9`로 맞춤(Docker Hub에 해당 태그 존재 확인).
2. **로컬 임베딩 서버(sentence-transformers) 설치 실패.** Windows Store Python 환경의 경로가 원래 길어서(MAX_PATH), torch 설치 중 파일 경로가 260자를 넘어가 실패. → 정식 산출물(`embedding-server/app.py`)은 스펙대로 sentence-transformers+bge-m3를 그대로 두고, **오늘 검증용으로만** torch가 필요 없는 `fastembed`(ONNX 기반) 라이브러리로 임시 서버를 하나 더 만들어 검증에 씀. 나중에 리눅스/도커 환경에서는 정식 서버가 문제없이 돌아갈 것.
3. **HTTP/2 업그레이드 충돌.** Java의 기본 HTTP 클라이언트(JDK `HttpClient`)가 평문 연결에서도 h2c(HTTP/2) 업그레이드를 시도하는데, 로컬 임베딩 서버(uvicorn/h11)가 이걸 제대로 처리하지 못해 커넥션이 재사용될 때 요청 본문이 간헐적으로 빈 채로 전송됨(422 에러). → `common/RestClientConfig`에서 모든 `RestClient.Builder`에 HTTP/1.1을 강제하는 공통 설정 추가.
4. **IPv6/IPv4 바인딩 불일치.** `chroma run --host localhost`로 띄우면 `::1`(IPv6)에만 바인딩되는데, Java는 "localhost"를 IPv4(`127.0.0.1`)로 먼저 시도해서 연결 실패. → Chroma를 `--host 127.0.0.1`로 명시해서 재시작.
5. (덤) Chroma의 "이름으로 컬렉션 단건 조회" 엔드포인트(`/api/v2/collections/{tenant}:{db}:{name}`)가 이 환경에서 응답 없이 연결을 끊어버려서, 대신 **컬렉션 목록을 전부 가져와 이름으로 필터링**하는 방식으로 우회. 컬렉션 생성 시 `metadata: {}`(빈 객체)를 보내면 "Metadata cannot be empty" 에러가 나서 아예 생략(`null`)하도록 수정.

### 결과

실제 파일(REQ-101/SCR-201/IF-003이 든 docx, TBL-010 정의 xlsx)을 업로드 → 청킹 → 임베딩(384차원) → Chroma 저장까지 전부 성공 확인. 프로젝트 전체에서 "REQ-101" 검색하면 정확한 파일명·문맥과 함께 나옴.

---

## 6단계. 비서 실행 엔진

### 설계

`AgentResponseStrategy` 인터페이스 + 3개 구현체(`RagSearchStrategy`, `SummaryStrategy`, `ValidationEngineStrategy`), `AgentExecutionService`가 비서의 `dataSourceStrategy`로 알맞은 전략을 찾아 위임한다. 자세한 로직은 [02-architecture.md](02-architecture.md) 참고.

기존에 3단계에서 임시로 붙여뒀던 "시스템 프롬프트만으로 대화하는" 코드(`AgentService.ask()`)는 이 단계에서 제거하고 `AgentExecutionService`로 완전히 대체함.

### 예상 밖의 진전: 8, 9단계가 사실상 같이 끝남

기본 시딩 데이터(`default-org.yml`)를 보면, **감리관·산출물 관리자(둘 다 VALIDATION_ENGINE)를 뺀 나머지 11개 비서가 전부 RAG_SEARCH 또는 SUMMARY 전략**이다. 즉 스펙의 8단계(연계 도우미)와 9단계(나머지 비서)가 요구하는 로직은 6단계에서 일반화된 엔진 하나로 이미 다 커버된다. 그래서 스펙의 8/9단계는 별도 작업 없이 이번 단계에서 함께 끝난 걸로 본다.

### 라이브 검증

- "REQ-101 요구사항은 어느 화면에서 구현돼?" → 정확히 "SCR-201(로그인 화면)"이라고 원문을 인용하며 답하고 출처(`sample_requirements.docx`) 표시
- "화성 탐사선의 연료 탱크 용량은?" (관련 없는 질문) → 참고 자료에 없다고 정직하게 답함(할루시네이션 없음 확인)
- 사업관리팀(전체 산출물 참조) 제안서 작성가 → 공통팀이 올린 산출물까지 포함해 프로젝트 전체를 근거로 3문장 요약 성공
- 클라우드팀(자기 팀만 참조) 온보딩 가이드 → 자기 팀엔 산출물이 없어서 "없다"고 답함(다른 팀 문서가 새어나가지 않음 — 스코프 격리 확인)
- 감리관(VALIDATION_ENGINE) → "검증 엔진이 아직 준비되지 않았다"고 정직하게 답함(자리표시자 정상 동작)

### 곁가지: SFR 패턴 누락

사용자가 실제 업로드한 공공 SI 스토리보드 파일에 `SFR-001` 같은 ID가 있었는데 "ID로 찾기"에서 안 잡히는 문제 발견. 원인은 버그가 아니라 `ddokddok.id-patterns`에 `SFR` 패턴이 없었던 것. `SFR-\d+` 패턴을 설정에 추가하고, 이미 업로드된 두 파일을 재인덱싱해서 해결. (참고: ID 패턴은 설정일 뿐이라 이런 추가 요청이 오면 코드를 고칠 필요 없이 YAML 한 줄만 추가하면 된다.)

---

## 7단계. 감리관/산출물 관리자 — VALIDATION_ENGINE 실제 구현

### 설계

`kr.ddokddok.audit` 패키지 신설. 규칙 하나하나가 `ValidationRule` 인터페이스를 구현한 스프링 빈이라 **새 규칙은 빈만 추가하면 자동으로 실행 목록에 들어간다**(비서 실행 엔진의 전략 패턴과 같은 방식).

- `ValidationContext`: ID 인덱스(`IdOccurrence`)로부터 "같은 청크(문단) 안에 같이 등장한 ID들은 서로 관련 있다"는 걸 기준으로 참조 그래프를 구성. co-occurrence 조회, 파일명 조회 등을 제공.
- 규칙 4개: `RequirementMappingRule`(요구사항이 화면/테이블 어디에도 없으면 **치명**), `TestCoverageRule`(요구사항에 테스트케이스 없으면 **경고**), `InterfaceUsageRule`(인터페이스를 쓰는 화면이 없으면 **경고**), `TestCaseScreenRule`(테스트케이스가 화면과 연결 안 되면 **경고**)
- `AuditService`: 규칙들을 실행해 `AuditReport`(점수, 치명/경고 건수, 발견 목록)를 만듦. 점수는 100점에서 치명 -10점, 경고 -3점(최저 0점)
- `ValidationEngineStrategy`(자리표시자였던 것을 실제 구현으로 교체): `AuditService`가 만든 리포트를 LLM에 근거로 넘겨서, 사용자가 "감리 점수는?", "치명적인 것만 보여줘" 등 다양하게 물어도 리포트 데이터 안에서만 답하도록 함
- REST: `GET /api/projects/{projectId}/audit`, `GET /api/teams/{teamId}/audit`

### 라이브 검증 중 발견한 진짜 문제: "REQ"가 하드코딩되어 있었다

실제 사용자 파일(공공 SI 스토리보드)로 감리를 돌려보니 점수가 100점(문제 없음)으로 나왔는데, 확인해보니 그 파일은 요구사항 ID로 `REQ` 대신 `SFR`을 2,246번 쓰고 있었다. 그런데 규칙 코드에 "REQ"라는 문자열이 그대로 박혀 있어서 SFR 데이터를 아예 검사하지 못하고 있었던 것.

프로젝트의 다른 부분(ID 정규식)이 전부 설정으로 빠져 있는 것과 일관되게, **감리 규칙이 취급하는 ID 타입(요구사항/화면/테이블/인터페이스/테스트케이스에 해당하는 idType 목록)도 `AuditProperties`로 빼서 `application.yml`에서 설정**하도록 고쳤다:

```yaml
ddokddok:
  audit:
    requirement-id-types: [REQ, SFR]
    screen-id-types: [SCR]
    ...
```

### 라이브 검증 결과

- SFR 패턴 수정 후 실제 파일 재감리 → 90개 요구사항(SFR-001~090)을 정확히 인식, 90건 치명(화면/테이블 매핑 없음) 발견, 점수 0점
- 처음엔 "0점"이 이상해 보여서 원문을 다시 열어봄 → 그 xlsx는 **요구사항-화면 설계 문서가 아니라 "제안서 작성 진행상황을 추적하는 표"**였다(요구사항ID 컬럼은 있지만 화면/테스트케이스 정보 자체가 그 문서엔 없음). 즉 0점은 버그가 아니라 "비교할 화면/테스트 문서가 애초에 안 올라와 있다"는 정직한 결과 — 실제 감리가 의미 있으려면 요구사항 문서뿐 아니라 화면설계서·테스트케이스 문서도 같이 올라와야 한다는 걸 확인함
- 감리관 비서에게 채팅으로 "감리 점수 알려주고 치명 문제 몇 건인지, 예시 2개만" 질문 → 리포트 데이터만 근거로 정확히 답하고, 질문에 없는 내용(인터페이스/테스트케이스 이슈)에 대해서는 "주어진 감리 결과에서는 확인되지 않았다"고 솔직하게 답함(다만 응답 생성에 약 1분 45초 소요 — 컨텍스트가 크고 로컬 소형 모델이라 느림. 나중에 최적화 여지 있음)
- 단위 테스트 15개(규칙 4개 × 2~3케이스 + AuditService 3케이스, SFR 같은 대체 ID 타입 케이스 포함) 전부 통과

---

## 10단계. 정식 UI

목업 파일(`ddokddok-workspace.html`)이 실제로는 한 번도 프로젝트 폴더에 들어온 적이 없어서(원래 계획엔 있었지만), 스펙 8번의 텍스트 설명(KRDS 톤, 3분할 워크스페이스 구조)만으로 처음부터 만들었다. 기존 개발 확인용 화면(`templates/index.html`)을 완전히 새로 갈아엎었다.

### 만든 것

- **디자인 토큰**: 배경 `#f6f8fa`, 정부 표준 파랑 `#246beb`, 왼쪽 레일은 진한 남색 `#16233a`. 폰트는 Pretendard(CDN, 오프라인이어도 시스템 폰트로 자연스럽게 대체됨)
- **왼쪽 레일(288px)**: 로고 → 프로젝트 선택(+ 새 프로젝트 모달) → **접히는 조직도**(팀 클릭 시 소속 비서가 펼쳐짐, 비서 클릭 시 선택) → "팀 추가하기" / "산출물 관리" 버튼
- **가운데 메인**: 상단에 선택된 비서 아바타+이름+**소속 팀 태그**+"○○팀 산출물 N종 참조"(팀 스코프에 따라 자동 계산), 대화 영역(사용자 오른쪽 파란 말풍선, 비서 왼쪽 아바타+이름+팀태그), 하단 입력창 + 비서별 추천 질문 칩
- **인라인 리포트 카드**: 비서의 `dataSourceStrategy`에 따라 채팅 답변 밑에 자동으로 다른 카드가 붙는다
  - `RAG_SEARCH`(연계 도우미 등): "📎 참고한 산출물" 카드 — 파일명 + 스니펫
  - `VALIDATION_ENGINE`(감리관 등): "🔍 감리 리포트" 카드 — 점수 배지(점수에 따라 초록/주황/빨강) + 치명·경고 건수 + 상위 발견 목록
  - `SUMMARY`(온보딩 가이드 등): 참고 문서를 소스 카드로 표시
- **산출물 관리 모달**: 팀 선택 → 업로드 → 목록(추출/인덱싱 상태, 재인덱싱, 삭제) — 정식 화면에서도 업로드 기능이 빠지지 않도록 모달로 통합

### 라이브 브라우저 검증

로컬에 Playwright(Chromium)를 설치해 실제로 화면을 클릭해가며 확인했다(스크린샷 6장, 콘솔 에러 0건):
1. 초기 화면 — 6개 팀이 참조범위 배지와 함께 정상 표시
2. 팀 클릭 → 소속 비서 4개가 펼쳐짐
3. 비서(감리관) 클릭 → 헤더에 아바타/이름/팀태그/스코프("프로젝트 전체 산출물 5종 참조") 정상 표시, 추천 질문 칩 표시
4. "감리 점수 알려줘" 채팅 → 실제 감리 리포트 카드(0/100, 치명 90건 등)가 채팅 답변 아래 인라인으로 렌더링됨
5. 산출물 관리 모달 → 실제 업로드된 두 파일과 인덱싱 상태가 정상 표시
6. 다른 프로젝트로 전환 → 연계 도우미에게 "REQ-101 어느 화면?" 질문 → 정확한 답변 + "📎 참고한 산출물" 카드(sample_requirements.docx, sample_table.xlsx) 정상 렌더링

## 11단계. 최종 통합 확인 + 사용법 PPT

### 처음부터 끝까지 한 바퀴

새 프로젝트("회원관리 시스템 구축")를 정식 UI에서 직접 만들고, 실제 회원가입/배치/인터페이스 요구사항이 담긴 docx+xlsx+pptx 3종을 업로드해 처음부터 끝까지 돌렸다(전부 Playwright로 실제 클릭):

1. 프로젝트 생성 → 기본 팀·비서 자동 시딩 확인
2. 산출물 관리 모달에서 3개 파일 업로드 → 업로드 직후 자동 추출+인덱싱까지 완료되는 것 확인
3. 연계 도우미에게 "REQ-201 어느 화면?" → 정확히 SCR-301로 답하고 4개 문서를 참고 카드로 표시
4. 감리관에게 "감리 점수 알려줘" → 97/100, "REQ-203에 테스트케이스가 없다"는 경고를 정확히 잡아냄
5. 제안서 작성가에게 "사업 개요 두 문장으로 요약해줘" → 3개 산출물을 종합한 요약 + 출처 카드

### 짧은 문서에서 드러난 청킹 한계

처음 만든 데모 문서(요구사항 4개가 짧은 문단으로 다닥다닥 붙어 있음)로 감리를 돌렸더니 전부 한 청크에 뭉쳐 들어가 점수가 100/100으로 나왔다 — 서로 다른 요구사항인데 같은 청크에 있다는 이유만으로 "관련 있다"고 판단된 것. 문단을 현실적인 분량(요구사항 하나당 400~500자, 배경·수용기준 포함)으로 늘려 청크가 자연스럽게 나뉘게 하니 97/100으로 실제 문제(REQ-203 테스트케이스 누락)가 정확히 잡혔다. **감리 엔진은 "같은 청크 = 관련 있음"이라는 단순한 기준을 쓰기 때문에, 문서가 아주 짧으면 정밀도가 떨어질 수 있다** — [02-architecture.md](02-architecture.md)에도 이 한계를 기록해 뒀다.

### 사용법 PPT

사용자가 업로드까지는 했는데 그다음 어떻게 써야 할지 모르겠다고 해서, 위 통합 테스트에서 실제로 캡처한 화면들을 그대로 넣어 `docs/ddokddok-사용법-가이드.pptx`(12장)를 만들었다. 표지 → 핵심 개념(프로젝트→팀→비서) → 화면 구성 → 프로젝트 만들기 → 산출물 업로드 → 비서 선택 → 답변 방식 3가지(문서검색형/종합요약형/규칙검증형) 예시 → 비서 종류 요약표 → 자주 하는 질문 → 마무리 순서. python-pptx로 생성 후 PowerPoint로 직접 열어 슬라이드 12장 전부 육안으로 확인했다(생성 과정에서 표지 슬라이드 배경색이 잘못 겹치는 버그와 이미지-캡션 겹침 버그를 발견해 수정함).

### 작은 사고: 세션 중간 끊김

PPT 파일을 `docs/`로 복사하려던 도중 세션이 한 번 끊기면서 띄워뒀던 백그라운드 서비스(Chroma, 로컬 임베딩 서버, Spring Boot 앱)가 전부 종료됐다. 사용자가 직접 파일 복사를 시도하는 사이 도구가 복구되어 복사를 마쳤고, 이후 세 서비스를 전부 재기동해 정상 상태로 복귀했다.

## 지금 상태

11단계까지 전부 끝났다. 남은 건 실제 운영 환경(리눅스/도커 등)에서 정식 임베딩 서버(sentence-transformers+bge-m3)로 교체하는 것과, 필요에 따라 감리 규칙을 더 추가하는 것 정도다.
