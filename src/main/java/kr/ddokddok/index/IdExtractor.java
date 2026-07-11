package kr.ddokddok.index;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * 설정된 정규식(ddokddok.id-patterns)으로 텍스트에서 산출물 ID를 스캔한다.
 * 새 ID 체계는 application.yml에 패턴만 추가하면 인식되며 코드 수정이 필요 없다.
 */
@Component
public class IdExtractor {

    public record Match(String idType, String idValue, String snippet) {
    }

    private static final int SNIPPET_RADIUS = 40;

    private final List<CompiledPattern> compiledPatterns;

    public IdExtractor(IdPatternProperties properties) {
        this.compiledPatterns = properties.idPatterns() == null
                ? List.of()
                : properties.idPatterns().stream()
                        .map(p -> new CompiledPattern(p.name(), Pattern.compile(p.regex())))
                        .toList();
    }

    public List<Match> extract(String text) {
        List<Match> matches = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return matches;
        }
        for (CompiledPattern compiled : compiledPatterns) {
            Matcher matcher = compiled.pattern().matcher(text);
            while (matcher.find()) {
                String value = matcher.group();
                String snippet = buildSnippet(text, matcher.start(), matcher.end());
                matches.add(new Match(compiled.name(), value, snippet));
            }
        }
        return matches;
    }

    private static String buildSnippet(String text, int start, int end) {
        int from = Math.max(0, start - SNIPPET_RADIUS);
        int to = Math.min(text.length(), end + SNIPPET_RADIUS);
        String snippet = text.substring(from, to).replaceAll("\\s+", " ").trim();
        return (from > 0 ? "…" : "") + snippet + (to < text.length() ? "…" : "");
    }

    private record CompiledPattern(String name, Pattern pattern) {
    }
}
