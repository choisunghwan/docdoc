package kr.ddokddok.index;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class TextChunkerTest {

    private final TextChunker chunker = new TextChunker(new IndexingProperties(800));

    @Test
    void chunk_groupsShortParagraphsUntilMaxSize() {
        String text = "첫 번째 문단입니다.\n두 번째 문단입니다.\n세 번째 문단입니다.";

        List<String> chunks = chunker.chunk(text, 30);

        assertThat(chunks).hasSizeGreaterThan(1);
        for (String chunk : chunks) {
            assertThat(chunk.length()).isLessThanOrEqualTo(30 + 15); // 문단 하나가 넘으면 그대로 들어갈 수 있어 약간의 여유를 둠
        }
        assertThat(String.join(" ", chunks)).contains("첫 번째").contains("두 번째").contains("세 번째");
    }

    @Test
    void chunk_splitsSingleParagraphLongerThanMaxSize() {
        String longParagraph = "가".repeat(50);

        List<String> chunks = chunker.chunk(longParagraph, 20);

        assertThat(chunks).hasSize(3); // 20 + 20 + 10
        assertThat(String.join("", chunks)).isEqualTo(longParagraph);
    }

    @Test
    void chunk_returnsEmptyListForBlankText() {
        assertThat(chunker.chunk(null, 100)).isEmpty();
        assertThat(chunker.chunk("   \n  \n", 100)).isEmpty();
    }

    @Test
    void chunk_usesConfiguredDefaultChunkSize() {
        String text = "짧은 문단.";

        List<String> chunks = chunker.chunk(text);

        assertThat(chunks).containsExactly("짧은 문단.");
    }
}
