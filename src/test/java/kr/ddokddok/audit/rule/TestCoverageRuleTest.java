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

class TestCoverageRuleTest {

    private final TestCoverageRule rule =
            new TestCoverageRule(new kr.ddokddok.audit.AuditProperties(null, null, null, null, null));

    @Test
    void requirementWithTestCase_producesNoFinding() {
        IdOccurrence req = occurrence(DELIVERABLE_1, 0, "REQ", "REQ-101");
        IdOccurrence tc = occurrence(DELIVERABLE_1, 0, "TC", "TC-001");
        ValidationContext context = contextOf(req, tc);

        assertThat(rule.evaluate(context)).isEmpty();
    }

    @Test
    void requirementWithoutTestCase_producesWarning() {
        IdOccurrence req = occurrence(DELIVERABLE_1, 1, "REQ", "REQ-102");
        ValidationContext context = contextOf(req);

        List<ValidationFinding> findings = rule.evaluate(context);

        assertThat(findings).hasSize(1);
        assertThat(findings.get(0).severity()).isEqualTo(Severity.WARNING);
    }
}
