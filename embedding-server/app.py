"""
ddokddok 로컬 임베딩 서버 예시.
FastAPI + sentence-transformers(bge-m3)로 산출물 텍스트를 벡터로 변환한다.
모든 처리가 로컬에서 이뤄지며 외부로 텍스트가 나가지 않는다.

실행:
    pip install -r requirements.txt
    uvicorn app:app --host 0.0.0.0 --port 8001
"""

from fastapi import FastAPI
from pydantic import BaseModel
from sentence_transformers import SentenceTransformer

MODEL_NAME = "BAAI/bge-m3"

app = FastAPI(title="ddokddok local embedding server")
model = SentenceTransformer(MODEL_NAME)


class EmbedRequest(BaseModel):
    texts: list[str]


class EmbedResponse(BaseModel):
    embeddings: list[list[float]]


@app.post("/embed", response_model=EmbedResponse)
def embed(request: EmbedRequest) -> EmbedResponse:
    vectors = model.encode(request.texts, normalize_embeddings=True)
    return EmbedResponse(embeddings=vectors.tolist())


@app.get("/health")
def health() -> dict:
    return {"status": "ok", "model": MODEL_NAME}
