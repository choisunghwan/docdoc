package kr.ddokddok.index;

import java.util.UUID;

/**
 * 산출물 업로드/재인덱싱 요청 직후 발행된다. 임베딩은 시간이 걸릴 수 있어
 * 트랜잭션 커밋 후 비동기로 처리하고, 업로드 응답은 즉시 돌려준다.
 */
public record IndexingRequestedEvent(UUID deliverableId) {
}
