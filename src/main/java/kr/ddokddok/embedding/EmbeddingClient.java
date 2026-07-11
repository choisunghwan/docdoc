package kr.ddokddok.embedding;

import java.util.List;

/**
 * 산출물 청크를 벡터로 변환하는 임베딩 어댑터. 구현체는 설정(embedding.provider)에 따라
 * 로컬(bge-m3 FastAPI 서버, 기본) 또는 외부(개발용) 중 하나만 활성화된다.
 */
public interface EmbeddingClient {

    float[] embed(String text);

    List<float[]> embedBatch(List<String> texts);
}
