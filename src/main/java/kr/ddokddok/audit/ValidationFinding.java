package kr.ddokddok.audit;

import java.util.List;

/**
 * 검증 규칙 하나가 발견한 문제 하나.
 */
public record ValidationFinding(
        String ruleId,
        Severity severity,
        String idType,
        String idValue,
        String message,
        List<String> relatedFilenames
) {
}
