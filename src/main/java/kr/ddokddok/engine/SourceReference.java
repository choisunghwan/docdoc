package kr.ddokddok.engine;

import java.util.UUID;

/**
 * 비서 답변이 근거로 삼은 산출물 출처. UI에서 "출처: xxx.docx"처럼 표시하는 데 쓴다.
 */
public record SourceReference(UUID deliverableId, String filename, String snippet) {
}
