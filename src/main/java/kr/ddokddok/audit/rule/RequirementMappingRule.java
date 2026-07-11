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
 * 요구사항(REQ/SFR 등, 설정 가능)이 화면이나 테이블 중 어디에도 매핑되어 있지 않으면
 * 구현될 곳이 없다는 뜻이므로 치명(CRITICAL)으로 분류한다.
 */
@Component
@RequiredArgsConstructor
public class RequirementMappingRule implements ValidationRule {

    private final AuditProperties properties;

    @Override
    public String ruleId() {
        return "REQUIREMENT_MAPPING";
    }

    @Override
    public List<ValidationFinding> evaluate(ValidationContext context) {
        List<ValidationFinding> findings = new ArrayList<>();
        List<String> screenTypes = properties.screenIdTypesOrDefault();
        List<String> tableTypes = properties.tableIdTypesOrDefault();

        for (String reqId : context.distinctIdValuesOfAny(properties.requirementIdTypesOrDefault())) {
            boolean mappedToScreen = context.hasCoOccurrenceAny(reqId, screenTypes);
            boolean mappedToTable = context.hasCoOccurrenceAny(reqId, tableTypes);
            if (!mappedToScreen && !mappedToTable) {
                findings.add(new ValidationFinding(
                        ruleId(),
                        Severity.CRITICAL,
                        context.typeOf(reqId),
                        reqId,
                        reqId + " 요구사항이 화면이나 테이블 어디에도 매핑되어 있지 않습니다.",
                        context.filenamesOf(reqId)
                ));
            }
        }
        return findings;
    }
}
