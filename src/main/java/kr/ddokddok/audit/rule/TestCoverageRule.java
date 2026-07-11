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
 * 요구사항에 대응하는 테스트케이스가 하나도 없으면 경고(WARNING)로 분류한다.
 */
@Component
@RequiredArgsConstructor
public class TestCoverageRule implements ValidationRule {

    private final AuditProperties properties;

    @Override
    public String ruleId() {
        return "TEST_COVERAGE";
    }

    @Override
    public List<ValidationFinding> evaluate(ValidationContext context) {
        List<ValidationFinding> findings = new ArrayList<>();
        List<String> testCaseTypes = properties.testCaseIdTypesOrDefault();

        for (String reqId : context.distinctIdValuesOfAny(properties.requirementIdTypesOrDefault())) {
            if (!context.hasCoOccurrenceAny(reqId, testCaseTypes)) {
                findings.add(new ValidationFinding(
                        ruleId(),
                        Severity.WARNING,
                        context.typeOf(reqId),
                        reqId,
                        reqId + " 요구사항에 대한 테스트케이스가 없습니다.",
                        context.filenamesOf(reqId)
                ));
            }
        }
        return findings;
    }
}
