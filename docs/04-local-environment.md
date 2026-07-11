# 4. 로컬 개발 환경

## 지금 이 컴퓨터에 설치되어 있는 것

| 구성요소 | 상태 | 비고 |
|---|---|---|
| PostgreSQL 11 | 설치됨, 서비스로 실행 중, `ddokddok`/`ddokddok` 계정·DB 생성됨 | 기존에 이미 설치되어 있었음. 부팅 시 자동 실행 |
| PostgreSQL 16 | 설치만 됨, 미사용 | PG11 설치 도중 우연히 같이 깔림. 필요하면 나중에 이걸로 옮길 수 있음 |
| Ollama | 설치됨, 데몬 자동 실행 | 모델 `exaone3.5:2.4b` 다운로드 완료 |
| Docker | **미설치** | `docker-compose.yml`은 준비돼 있지만 안 씀. 대신 각 서비스를 pip/네이티브로 직접 실행 |
| Chroma | pip로 설치(`chromadb`, 1.5.9) | Docker 없이 `chroma run` CLI로 실행 |
| 임베딩 서버 | 검증용 임시 서버만 실행해봄 (`fastembed` 기반) | 정식 서버(`embedding-server/app.py`, sentence-transformers)는 이 Windows 환경에서 torch 설치가 막혀서 아직 못 돌려봄 |

## 서버 실행 방법

```powershell
cd C:\경로\ddokddok
.\mvnw.cmd spring-boot:run
```

`http://localhost:8080` → 개발 확인용 임시 화면(정식 화면 아님, [03-development-log.md](03-development-log.md) 참고)

## 인덱싱/RAG 기능까지 쓰려면 추가로 필요한 것

산출물 업로드 자체(추출·저장)는 Chroma나 임베딩 서버 없이도 된다. 하지만 **인덱싱(청킹→임베딩→Chroma 저장)과 비서의 RAG 답변**까지 쓰려면 아래 두 개도 떠 있어야 한다.

### Chroma (벡터 스토어)

```bash
python3 -m pip install chromadb
chroma run --host 127.0.0.1 --port 8000 --path <원하는 데이터 폴더>
```

⚠️ **반드시 `--host 127.0.0.1`로 지정할 것.** `--host localhost`로 띄우면 이 환경에서는 IPv6(`::1`)에만 바인딩되는데, Java 쪽은 IPv4로 먼저 접속을 시도해서 연결이 안 된다([03-development-log.md](03-development-log.md) 5단계 참고).

### 로컬 임베딩 서버

정식 산출물은 `embedding-server/app.py`(sentence-transformers + bge-m3)다. 이 리포지토리 어딘가(리눅스/도커 환경 권장)에서:

```bash
cd embedding-server
pip install -r requirements.txt
uvicorn app:app --host 0.0.0.0 --port 8001
```

**이 Windows(Windows Store Python) 환경에서는 torch 설치가 안 된다** — 설치 경로가 원래 길어서(`AppData\Local\Packages\...`) torch 패키지 안의 깊게 중첩된 라이선스 파일 경로가 Windows의 260자 경로 제한(MAX_PATH)을 넘어버림. 아래 중 하나로 우회:
- WSL2나 리눅스 환경에서 임베딩 서버를 돌린다 (권장 — 실제 배포 환경도 리눅스일 가능성이 높음)
- 이 환경에서 빠르게 검증만 하고 싶으면 `fastembed`(ONNX 기반, torch 불필요) 라이브러리로 임시 서버를 만든다. 코드는 5단계 개발 중 `scratchpad/verify_embedding_server.py`에 있던 것을 참고 — API 스펙(`POST /embed`, `{"texts": [...]}` → `{"embeddings": [[...]]}`)은 정식 서버와 동일하게 맞춰뒀다.

## 서비스 헬스체크

```bash
curl http://localhost:8080/api/projects       # 앱 서버
curl http://localhost:11434/api/tags          # Ollama
curl http://localhost:8000/api/v2/heartbeat   # Chroma (v1 heartbeat는 410 Gone이 정상)
curl http://localhost:8001/health             # 임베딩 서버
```

## application.yml 핵심 설정

```yaml
llm:
  provider: ollama          # ollama(로컬,기본) | claude(외부,개발용)
embedding:
  provider: local           # local(로컬,기본) | external(외부,개발용)
chroma:
  endpoint: http://localhost:8000
  collection-prefix: ddokddok
  tenant:                   # 비워두면 default_tenant
  database:                 # 비워두면 default_database
```

## 겪었던 문제들 (요약 — 자세한 원인은 [03-development-log.md](03-development-log.md) 5단계)

| 증상 | 원인 | 해결 |
|---|---|---|
| PostgreSQL 새 설치가 멈춘 것처럼 보임 | 이미 PG11이 5432 포트를 쓰고 있었음(설치는 실제로 계속 진행 중이었음) | 기존 PG11 그대로 사용 |
| Chroma 호출이 `410 Gone` | pip로 깐 chromadb가 docker-compose에 박아둔 버전(0.5.5)보다 훨씬 최신(1.5.9)이라 v1 API가 제거됨 | `ChromaClient`를 v2 API로 재작성 |
| 임베딩 서버 호출이 간헐적으로 422(빈 요청 본문) | JDK HttpClient의 h2c 업그레이드 시도를 uvicorn이 잘못 처리 | `RestClientConfig`에서 HTTP/1.1 강제 |
| Chroma 연결이 계속 실패(`ConnectException`) | Chroma가 `::1`(IPv6)에만 바인딩됨 | `chroma run --host 127.0.0.1`로 재시작 |
| Chroma 컬렉션 단건 조회가 응답 없이 끊김 | 이 버전의 `/api/v2/collections/{crn}` 엔드포인트 이슈로 추정 | 컬렉션 목록을 전부 가져와 이름으로 필터링하는 방식으로 우회 |
| sentence-transformers(torch) 설치 실패 | Windows Store Python 경로가 길어서 torch 내부 파일 경로가 MAX_PATH(260자) 초과 | 검증은 `fastembed`로 우회, 정식 서버는 리눅스/도커에서 실행 권장 |
