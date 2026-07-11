package kr.ddokddok.audit.rule;

import java.util.ArrayList;
import java.util.List;
import kr.ddokddok.audit.AuditProperties;
import kr.ddokddok.audit.Severity;
import kr.ddokddok.audit.ValidationContext;
import kr.ddokddok.audit.ValidationFinding;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 테스트케이스가 어떤 화면과도 연결되어 있지 않으면 경고(WARNING)로 분류한다.
 */
@Component
@RequiredArgsConstructor
public class TestCaseScreenRule implements ValidationRule {

    private final AuditProperties properties;

    @Override
    public String ruleId() {
        return "TEST_CASE_SCREEN";
    }

    @Override
    public List<ValidationFinding> evaluate(ValidationContext context) {
        List<ValidationFinding> findings = new ArrayList<>();
        List<String> screenTypes = properties.screenIdTypesOrDefault();

        for (String tcId : context.distinctIdValuesOfAny(properties.testCaseIdTypesOrDefault())) {
            if (!context.hasCoOccurrenceAny(tcId, screenTypes)) {
                findings.add(new ValidationFinding(
                        ruleId(),
                        Severity.WARNING,
                        context.typeOf(tcId),
                        tcId,
                        tcId + " 테스트케이스가 연결된 화면을 찾지 못했습니다.",
                        context.filenamesOf(tcId)
                ));
            }
        }
        return findings;
    }
}
