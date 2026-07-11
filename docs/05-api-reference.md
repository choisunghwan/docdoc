# 5. API 레퍼런스

모든 응답은 JSON. 에러는 `{"code": "...", "message": "..."}` 형태로 일관되게 내려온다(`GlobalExceptionHandler`).

## 프로젝트

| Method | Path | 설명 |
|---|---|---|
| POST | `/api/projects` | 프로젝트 생성. 기본 팀·비서(6팀/13비서)가 자동 시딩됨 |
| GET | `/api/projects` | 프로젝트 목록 |
| GET | `/api/projects/{projectId}` | 프로젝트 상세 (팀·비서 트리 포함) |
| PATCH | `/api/projects/{projectId}` | 이름/설명 수정 |
| DELETE | `/api/projects/{projectId}` | 삭제 (팀·비서·산출물까지 cascade 삭제) |

**Body 예시 (생성/수정)**: `{"name": "...", "description": "..."}`

## 팀

| Method | Path | 설명 |
|---|---|---|
| POST | `/api/projects/{projectId}/teams` | 팀 추가 |
| GET | `/api/teams/{teamId}` | 팀 상세 (소속 비서 포함) |
| PATCH | `/api/teams/{teamId}` | 팀 수정 |
| DELETE | `/api/teams/{teamId}` | 팀 삭제 (소속 비서·산출물까지 cascade) |

**Body 예시**: `{"name": "...", "icon": "🔗", "description": "...", "referenceScope": "TEAM_ONLY"}` (`referenceScope`: `TEAM_ONLY` \| `ALL_TEAMS`)

## 비서(Agent)

| Method | Path | 설명 |
|---|---|---|
| POST | `/api/teams/{teamId}/agents` | 비서 추가 |
| GET | `/api/agents/{agentId}` | 비서 상세 |
| PATCH | `/api/agents/{agentId}` | 비서 수정 |
| DELETE | `/api/agents/{agentId}` | 비서 삭제 |
| **POST** | **`/api/agents/{agentId}/ask`** | **비서에게 질문 → RAG/요약/검증엔진 전략에 따라 답변** |

**생성/수정 Body**: `{"name": "...", "icon": "🔍", "description": "...", "systemPrompt": "...", "dataSourceStrategy": "RAG_SEARCH", "suggestedQuestions": ["...", "..."]}` (`dataSourceStrategy`: `RAG_SEARCH` \| `VALIDATION_ENGINE` \| `SUMMARY`)

**`/ask` 요청**: `{"question": "REQ-101 요구사항은 어느 화면에서 구현돼?"}`

**`/ask` 응답**:
```json
{
  "answer": "REQ-101 요구사항은 로그인 화면(SCR-201)에서 구현됩니다...",
  "sources": [
    {"deliverableId": "...", "filename": "sample_requirements.docx", "snippet": "..."}
  ]
}
```
근거를 못 찾으면 `sources: []`이고 `answer`는 "찾지 못했다"는 고정 메시지(RAG_SEARCH), 산출물이 없으면 "산출물이 없다"(SUMMARY), VALIDATION_ENGINE 비서(감리관/산출물 관리자)는 아래 감리 리포트를 근거로 답한다.

## 감리(Audit)

| Method | Path | 설명 |
|---|---|---|
| GET | `/api/projects/{projectId}/audit` | 프로젝트 전체 추적성 검증 리포트 |
| GET | `/api/teams/{teamId}/audit` | 팀 범위 추적성 검증 리포트 |

**응답**:
```json
{
  "score": 84,
  "criticalCount": 1,
  "warningCount": 2,
  "requirementCount": 2,
  "interfaceCount": 1,
  "testCaseCount": 1,
  "findings": [
    {"ruleId": "REQUIREMENT_MAPPING", "severity": "CRITICAL", "idType": "REQ", "idValue": "REQ-102",
     "message": "REQ-102 요구사항이 화면이나 테이블 어디에도 매핑되어 있지 않습니다.", "relatedFilenames": ["spec.docx"]}
  ],
  "generatedAt": "2026-07-11T23:50:00Z"
}
```

점수는 100점에서 치명 이슈 1건당 -10점, 경고 1건당 -3점(최저 0점)이다. "같은 청크(문단) 안에 함께 등장한 ID들은 서로 관련 있다"는 것을 참조 관계의 기준으로 삼기 때문에, **요구사항 문서 하나만 올려놓고 화면/테스트케이스 문서를 안 올리면 당연히 점수가 낮게 나온다** — 버그가 아니라 "비교할 대상이 없다"는 뜻이다. 요구사항 ID로 REQ 외에 다른 이름(예: SFR)을 쓰면 `application.yml`의 `ddokddok.audit.requirement-id-types`에 추가하면 된다.

## 산출물(Deliverable)

| Method | Path | 설명 |
|---|---|---|
| POST | `/api/teams/{teamId}/deliverables` | 다중 파일 업로드(`multipart/form-data`, 필드명 `files`). 업로드 성공 시 자동 인덱싱 트리거 |
| GET | `/api/teams/{teamId}/deliverables` | 팀별 산출물 목록 (텍스트 본문은 제외) |
| GET | `/api/projects/{projectId}/deliverables` | 프로젝트 전체 산출물 목록 |
| GET | `/api/deliverables/{deliverableId}` | 산출물 상세 (추출된 텍스트 전문 포함) |
| DELETE | `/api/deliverables/{deliverableId}` | 삭제 (파일시스템 원본 + Chroma 인덱스도 함께 정리) |
| POST | `/api/deliverables/{deliverableId}/reindex` | 재인덱싱 (ID 패턴을 새로 추가했을 때 등) |

**업로드 응답** (파일별 결과 배열):
```json
[
  {"filename": "req.docx", "success": true, "deliverable": { "...": "..." }, "errorMessage": null},
  {"filename": "old.hwp", "success": false, "deliverable": null, "errorMessage": "HWP/HWPX 형식은 추후 지원 예정입니다: old.hwp"}
]
```

산출물 응답의 `extractionStatus`(`SUCCESS`\|`FAILED`)는 POI 텍스트 추출 성공 여부, `indexingStatus`(`PENDING`\|`INDEXED`\|`FAILED`)는 Chroma 인덱싱 성공 여부를 나타낸다 — 둘은 별개다.

## 인덱스 조회

| Method | Path | 설명 |
|---|---|---|
| GET | `/api/deliverables/{deliverableId}/id-occurrences` | 이 산출물 안에서 발견된 모든 ID 목록 |
| GET | `/api/projects/{projectId}/id-index?idValue=REQ-101` | 프로젝트 전체에서 특정 ID(**정확히 일치**)가 어느 파일에 있는지 검색 |

`idValue`는 부분/키워드 검색이 아니라 정확한 문자열 일치다. "REQ" 같은 접두어만으로는 안 찾아지고 `REQ-101`처럼 정확히 써야 한다.

## 기타

| Method | Path | 설명 |
|---|---|---|
| GET | `/` | 개발 확인용 임시 화면 (정식 UI 아님) |
