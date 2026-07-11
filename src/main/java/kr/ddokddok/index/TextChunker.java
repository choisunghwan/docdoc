package kr.ddokddok.index;

import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 산출물 원문을 문단 단위로 묶어 임베딩하기 좋은 크기의 청크로 분할한다.
 */
@Component
@RequiredArgsConstructor
public class TextChunker {

    private final IndexingProperties properties;

    public List<String> chunk(String text) {
        return chunk(text, properties.chunkSizeOrDefault());
    }

    public List<String> chunk(String text, int maxChunkSize) {
        List<String> chunks = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return chunks;
        }

        StringBuilder current = new StringBuilder();
        for (String rawParagraph : text.split("\\r?\\n+")) {
            String paragraph = rawParagraph.trim();
            if (paragraph.isEmpty()) {
                continue;
            }

            if (current.length() > 0 && current.length() + paragraph.length() + 1 > maxChunkSize) {
                chunks.add(current.toString().trim());
                current.setLength(0);
            }

            if (paragraph.length() > maxChunkSize) {
                if (current.length() > 0) {
                    chunks.add(current.toString().trim());
                    current.setLength(0);
                }
                for (int i = 0; i < paragraph.length(); i += maxChunkSize) {
                    chunks.add(paragraph.substring(i, Math.min(paragraph.length(), i + maxChunkSize)));
                }
            } else {
                if (current.length() > 0) {
                    current.append('\n');
                }
                current.append(paragraph);
            }
        }

        if (current.length() > 0) {
            chunks.add(current.toString().trim());
        }
        return chunks;
    }
}
