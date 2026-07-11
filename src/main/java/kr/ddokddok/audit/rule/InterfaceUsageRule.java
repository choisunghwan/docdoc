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
 * 인터페이스가 정의되어 있지만 어떤 화면에서도 사용되지 않으면 경고(WARNING)로 분류한다.
 */
@Component
@RequiredArgsConstructor
public class InterfaceUsageRule implements ValidationRule {

    private final AuditProperties properties;

    @Override
    public String ruleId() {
        return "INTERFACE_USAGE";
    }

    @Override
    public List<ValidationFinding> evaluate(ValidationContext context) {
        List<ValidationFinding> findings = new ArrayList<>();
        List<String> screenTypes = properties.screenIdTypesOrDefault();

        for (String ifId : context.distinctIdValuesOfAny(properties.interfaceIdTypesOrDefault())) {
            if (!context.hasCoOccurrenceAny(ifId, screenTypes)) {
                findings.add(new ValidationFinding(
                        ruleId(),
                        Severity.WARNING,
                        context.typeOf(ifId),
                        ifId,
                        ifId + " 인터페이스가 정의되어 있으나 이를 사용하는 화면을 찾지 못했습니다.",
                        context.filenamesOf(ifId)
                ));
            }
        }
        return findings;
    }
}
