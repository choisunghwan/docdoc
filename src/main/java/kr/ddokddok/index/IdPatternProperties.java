package kr.ddokddok.index;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 산출물 ID 스캔용 정규식 목록. application.yml의 ddokddok.id-patterns 항목만 추가하면
 * 새 ID 체계(예: TC-\d+ 외 추가 규칙)도 코드 수정 없이 인식한다.
 */
@ConfigurationProperties(prefix = "ddokddok")
public record IdPatternProperties(List<IdPattern> idPatterns) {

    public record IdPattern(String name, String label, String regex) {
    }
}
