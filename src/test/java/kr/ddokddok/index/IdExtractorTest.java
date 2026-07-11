package kr.ddokddok.index;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.List;
import org.junit.jupiter.api.Test;

class IdExtractorTest {

    private final IdExtractor extractor = new IdExtractor(new IdPatternProperties(List.of(
            new IdPatternProperties.IdPattern("REQ", "요구사항", "REQ-\\d+"),
            new IdPatternProperties.IdPattern("SCR", "화면", "SCR-\\d+")
    )));

    @Test
    void extract_findsAllConfiguredIdPatterns() {
        String text = "REQ-101: 사용자는 로그인 화면(SCR-201)에서 로그인한다. 또한 REQ-102도 관련있다.";

        List<IdExtractor.Match> matches = extractor.extract(text);

        assertThat(matches)
                .extracting(IdExtractor.Match::idType, IdExtractor.Match::idValue)
                .containsExactly(
                        tuple("REQ", "REQ-101"),
                        tuple("REQ", "REQ-102"),
                        tuple("SCR", "SCR-201")
                );
    }

    @Test
    void extract_includesSurroundingSnippet() {
        String text = "이 요구사항은 REQ-101 화면에 대한 것이다.";

        List<IdExtractor.Match> matches = extractor.extract(text);

        assertThat(matches).hasSize(1);
        assertThat(matches.get(0).snippet()).contains("REQ-101");
    }

    @Test
    void extract_returnsEmptyForTextWithoutIds() {
        assertThat(extractor.extract("아무 ID도 없는 문장입니다.")).isEmpty();
        assertThat(extractor.extract(null)).isEmpty();
    }
}
