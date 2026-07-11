package kr.ddokddok.audit.rule;

import static kr.ddokddok.audit.ValidationContextTestSupport.DELIVERABLE_1;
import static kr.ddokddok.audit.ValidationContextTestSupport.contextOf;
import static kr.ddokddok.audit.ValidationContextTestSupport.occurrence;
import static org.assertj.core.api.Assertions.assertThat;

import kr.ddokddok.audit.Severity;
import kr.ddokddok.audit.ValidationContext;
import kr.ddokddok.audit.ValidationFinding;
import kr.ddokddok.index.IdOccurrence;
import java.util.List;
import org.junit.jupiter.api.Test;

class InterfaceUsageRuleTest {

    private final InterfaceUsageRule rule =
            new InterfaceUsageRule(new kr.ddokddok.audit.AuditProperties(null, null, null, null, null));

    @Test
    void interfaceUsedByScreen_producesNoFinding() {
        IdOccurrence ifOcc = occurrence(DELIVERABLE_1, 0, "IF", "IF-003");
        IdOccurrence scr = occurrence(DELIVERABLE_1, 0, "SCR", "SCR-201");
        ValidationContext context = contextOf(ifOcc, scr);

        assertThat(rule.evaluate(context)).isEmpty();
    }

    @Test
    void interfaceWithoutScreenUsage_producesWarning() {
        IdOccurrence ifOcc = occurrence(DELIVERABLE_1, 1, "IF", "IF-004");
        ValidationContext context = contextOf(ifOcc);

        List<ValidationFinding> findings = rule.evaluate(context);

        assertThat(findings).hasSize(1);
        assertThat(findings.get(0).severity()).isEqualTo(Severity.WARNING);
    }
}
