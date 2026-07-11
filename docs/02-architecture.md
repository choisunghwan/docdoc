# 2. 시스템 구조

## 패키지 구조

```
kr.ddokddok
├── DdokddokApplication.java      # 메인 클래스 (@EnableJpaAuditing, @ConfigurationPropertiesScan)
├── common/                       # 여러 패키지가 공유하는 것들
│   ├── BaseTimeEntity             # createdAt/updatedAt 자동 관리
│   ├── NotFoundException / UnsupportedFileTypeException / ApiErrorResponse
│   ├── GlobalExceptionHandler     # 예외 → 일관된 JSON 에러 응답
│   └── RestClientConfig           # 모든 RestClient가 공유하는 HTTP/1.1 강제 설정
├── org/                          # 프로젝트/팀/비서 도메인 (3계층 조직도)
│   ├── Project / Team / Agent     # 엔티티
│   ├── *Repository, *Service, *Controller
│   ├── seed/                      # 기본 팀·비서 자동 시딩 (YAML 기반)
│   └── dto/
├── deliverable/                  # 산출물 업로드·저장·추출
│   ├── Deliverable                # 엔티티 (원문 텍스트 + 추출/인덱싱 상태 보관)
│   ├── PoiTextExtractor           # docx/xlsx/pptx 텍스트 추출
│   └── DeliverableService / Controller
├── index/                        # 인덱싱 파이프라인 (ID추출 + 청킹 + 임베딩 + Chroma)
│   ├── TextChunker / IdExtractor
│   ├── ChromaClient               # Chroma v2 API HTTP 클라이언트
│   ├── IdOccurrence                # ID → 파일 위치 인덱스
│   └── IndexingService
├── llm/                          # LLM 어댑터
│   ├── LlmClient (인터페이스)
│   └── OllamaAdapter(로컬,기본) / ClaudeAdapter(외부,개발용)
├── embedding/                    # 임베딩 어댑터
│   ├── EmbeddingClient (인터페이스)
│   └── LocalEmbeddingAdapter(로컬,기본) / ExternalEmbeddingAdapter(외부,개발용)
├── engine/                       # 비서 실행 엔진
│   ├── AgentResponseStrategy (인터페이스)
│   ├── RagSearchStrategy / SummaryStrategy / ValidationEngineStrategy
│   └── AgentExecutionService      # 비서의 dataSourceStrategy로 전략을 골라 위임
└── web/
    └── HomeController             # 개발 확인용 임시 화면("/")
```

## 도메인 모델: Project → Team → Agent

- `Team.referenceScope` (`TEAM_ONLY` | `ALL_TEAMS`)로 그 팀 소속 비서가 **자기 팀 산출물만** 볼지, **프로젝트 전체**를 볼지 결정한다. 사업관리팀은 `ALL_TEAMS`, 나머지는 기본 `TEAM_ONLY`.
- `Agent.dataSourceStrategy` (`RAG_SEARCH` | `VALIDATION_ENGINE` | `SUMMARY`)로 그 비서가 어떤 방식으로 답을 만들지 결정한다.
- 기본 팀·비서 세트는 `src/main/resources/seed/default-org.yml`에 정의되어 있고, 프로젝트를 만들 때 `DefaultOrgSeeder`가 이 YAML을 읽어 자동으로 만든다. **새 팀/비서를 기본값에 추가하려면 이 YAML만 고치면 되고 자바 코드는 건드릴 필요가 없다.**

## 어댑터 패턴: LLM / 임베딩

```java
public interface LlmClient {
    String ask(String systemPrompt, String userPrompt);
    String summarize(String documentText);
}
```

`OllamaAdapter`(기본)와 `ClaudeAdapter`가 이 인터페이스를 구현하고, `@ConditionalOnProperty(prefix="llm", name="provider", ...)`로 설정값 하나에 따라 둘 중 하나만 스프링 빈으로 활성화된다. `EmbeddingClient`도 동일한 패턴(`LocalEmbeddingAdapter` / `ExternalEmbeddingAdapter`).

모든 어댑터는 스프링이 자동 구성해 주는 `RestClient.Builder`를 생성자로 주입받는다(직접 `RestClient.builder()`를 호출하지 않음). 이렇게 하면:
1. 테스트에서 `MockRestServiceServer.bindTo(builder)`로 실제 HTTP 호출 없이 요청/응답 형식을 검증할 수 있고,
2. `common/RestClientConfig`에서 등록한 공통 설정(HTTP/1.1 강제 — [로컬 환경 문서](04-local-environment.md) 참고)이 모든 어댑터에 일괄 적용된다.

## 비서 실행 엔진 (핵심)

`AgentExecutionService`가 `/api/agents/{id}/ask` 요청을 받으면:

1. 비서(Agent)와 소속 팀(Team)을 조회한다.
2. 비서의 `dataSourceStrategy`에 맞는 `AgentResponseStrategy` 구현체를 찾아 위임한다.
3. 새 전략을 추가하고 싶으면 `AgentResponseStrategy`를 구현한 `@Component`를 하나 더 등록하기만 하면 된다 — `AgentExecutionService`는 전략 목록을 순회해서 `supports()`로 매핑을 만들기 때문에 이 서비스 코드를 고칠 필요가 없다.

### RagSearchStrategy (RAG_SEARCH)

가장 많이 쓰이는 전략. 스펙에서 말하는 "연계/도메인 도우미"의 로직 그 자체다.

1. 질문에서 ID 패턴(`REQ-101` 등)이 감지되면 → `IdOccurrenceRepository`에서 **정확 매칭**을 먼저 찾는다(팀 스코프에 맞춰 `teamId` 또는 `projectId`로 필터링).
2. 질문을 임베딩해서 → **Chroma 의미검색**을 한다(마찬가지로 `where` 필터로 팀 스코프 강제).
3. 두 결과를 합쳐서(중복 제거) LLM 컨텍스트로 넣는다.
4. **근거 청크를 하나도 못 찾으면 LLM을 아예 호출하지 않고** 고정 메시지로 "찾지 못했다"고 답한다 — 근거 없는 내용 생성을 원천 차단.
5. 근거가 있으면, 시스템 프롬프트에 "참고 자료에 없는 내용은 모른다고 답하라"는 지시를 덧붙이고, 참고 자료 + 질문을 LLM에 넘겨 답을 만든 뒤, 사용한 출처(`SourceReference`: 파일명, 스니펫)를 함께 반환한다.

### SummaryStrategy (SUMMARY)

제안서 작성가, 온보딩 가이드처럼 여러 산출물을 종합해야 하는 비서용. 팀(또는 스코프가 `ALL_TEAMS`면 프로젝트 전체) 산출물 원문을 통째로(문서당 최대 1500자, 최대 6개 문서) 근거로 넣어 LLM에 질문한다.

### ValidationEngineStrategy (VALIDATION_ENGINE)

감리관/산출물 관리자가 쓰는 전략. `kr.ddokddok.audit` 패키지의 규칙 기반 검증 엔진(`AuditService`)이 만든 리포트(점수, 치명/경고 이슈 목록)를 근거로 LLM이 질문에 답한다. 검증 엔진 자체의 구조는 아래 참고.

## 감리(추적성 검증) 엔진

`kr.ddokddok.audit` 패키지. 비서 실행 엔진의 전략 패턴과 같은 방식으로 설계했다 — `ValidationRule` 인터페이스를 구현한 스프링 빈을 추가하기만 하면 `AuditService`가 자동으로 실행 목록에 포함시킨다.

```
IdOccurrence 목록(같은 프로젝트/팀)
  → ValidationContext로 참조 그래프 구성
     ("같은 청크 안에 같이 등장한 ID들은 서로 관련 있다"가 참조 관계의 기준)
  → 등록된 모든 ValidationRule 실행 → ValidationFinding 목록
  → 심각도별 개수 집계, 점수 계산(100 - 치명×10 - 경고×3, 최저 0)
  → AuditReport
```

기본 규칙 4개:

| 규칙 | 심각도 | 내용 |
|---|---|---|
| `RequirementMappingRule` | CRITICAL | 요구사항이 화면·테이블 어디에도 매핑 안 됨 |
| `TestCoverageRule` | WARNING | 요구사항에 테스트케이스가 없음 |
| `InterfaceUsageRule` | WARNING | 인터페이스를 사용하는 화면이 없음 |
| `TestCaseScreenRule` | WARNING | 테스트케이스가 화면과 연결 안 됨 |

**"요구사항"/"화면" 등이 어떤 idType을 가리키는지도 설정으로 뺐다** (`AuditProperties`, `application.yml`의 `ddokddok.audit.*`). 프로젝트마다 REQ 대신 SFR 같은 다른 이름을 쓸 수 있기 때문에 규칙 코드에 "REQ"를 하드코딩하지 않는다 — 실제로 개발 중 이 부분을 하드코딩했다가 실제 사용자 데이터(SFR 사용)를 놓친 적이 있다([03-development-log.md](03-development-log.md) 7단계 참고).

⚠️ **알려진 한계**: co-occurrence(같은 청크 안 동시 등장)를 참조 관계의 기준으로 삼기 때문에, 요구사항 문서 하나만 인덱싱되어 있고 화면/테스트케이스 문서가 없으면 당연히 모든 요구사항이 "매핑 없음"으로 나온다. 실제로 의미 있는 감리 결과를 보려면 관련된 여러 문서 종류가 함께 업로드·인덱싱되어 있어야 한다.

## 인덱싱 파이프라인

```
업로드된 파일
  → PoiTextExtractor로 텍스트 추출 (Deliverable.extractedText에 저장)
  → TextChunker로 문단 단위 청킹 (문서당 여러 개의 청크, ~800자)
  → 청크마다 IdExtractor로 ID 스캔 → IdOccurrence 테이블에 저장 (파일·위치 인덱스)
  → 청크마다 EmbeddingClient로 벡터화
  → ChromaClient로 벡터+메타데이터(projectId, teamId, deliverableId, filename, chunkIndex)를 Chroma에 저장
```

업로드 성공 직후 자동으로 실행되며(`DeliverableService.upload()` → `IndexingService.index()`), 실패해도 업로드 자체는 막지 않고 `Deliverable.indexingStatus`를 `FAILED`로 남긴다. `POST /api/deliverables/{id}/reindex`로 언제든 재시도할 수 있다.

Chroma는 **프로젝트/팀마다 컬렉션을 따로 만들지 않고 전체가 컬렉션 하나(`{prefix}_deliverables`)를 공유**하며, 팀·프로젝트 스코프는 청크 메타데이터와 조회 시의 `where` 필터로 구분한다. 이렇게 하면 컬렉션을 동적으로 만들고 관리하는 복잡도가 없어진다.

## ID 패턴은 데이터다

`application.yml`의 `ddokddok.id-patterns` 목록이 곧 "어떤 ID 체계를 인식할지"를 정의한다:

```yaml
ddokddok:
  id-patterns:
    - name: REQ
      label: 요구사항
      regex: "REQ-\\d+"
    - name: SFR
      label: 소프트웨어 요구사항
      regex: "SFR-\\d+"
    # 새 ID 체계는 여기에 항목만 추가하면 끝. 코드 수정 불필요.
```

`IdExtractor`는 이 목록을 순회하며 정규식을 컴파일해 쓸 뿐, 특정 ID 이름을 코드에 하드코딩하지 않는다.
