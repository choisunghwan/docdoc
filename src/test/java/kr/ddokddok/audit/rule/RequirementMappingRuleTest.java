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

class RequirementMappingRuleTest {

    private final RequirementMappingRule rule =
            new RequirementMappingRule(new kr.ddokddok.audit.AuditProperties(null, null, null, null, null));

    @Test
    void requirementMappedToScreen_producesNoFinding() {
        IdOccurrence req = occurrence(DELIVERABLE_1, 0, "REQ", "REQ-101");
        IdOccurrence scr = occurrence(DELIVERABLE_1, 0, "SCR", "SCR-201");
        ValidationContext context = contextOf(req, scr);

        assertThat(rule.evaluate(context)).isEmpty();
    }

    @Test
    void requirementWithoutScreenOrTable_producesCriticalFinding() {
        IdOccurrence req = occurrence(DELIVERABLE_1, 1, "REQ", "REQ-102");
        ValidationContext context = contextOf(req);

        List<ValidationFinding> findings = rule.evaluate(context);

        assertThat(findings).hasSize(1);
        assertThat(findings.get(0).severity()).isEqualTo(Severity.CRITICAL);
        assertThat(findings.get(0).idValue()).isEqualTo("REQ-102");
    }

    @Test
    void requirementMappedOnlyToTable_producesNoFinding() {
        IdOccurrence req = occurrence(DELIVERABLE_1, 2, "REQ", "REQ-103");
        IdOccurrence tbl = occurrence(DELIVERABLE_1, 2, "TBL", "TBL-010");
        ValidationContext context = contextOf(req, tbl);

        assertThat(rule.evaluate(context)).isEmpty();
    }
}
