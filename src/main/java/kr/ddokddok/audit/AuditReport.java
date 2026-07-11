package kr.ddokddok.audit;

import java.time.Instant;
import java.util.List;

public record AuditReport(
        int score,
        int criticalCount,
        int warningCount,
        int requirementCount,
        int interfaceCount,
        int testCaseCount,
        List<ValidationFinding> findings,
        Instant generatedAt
) {
}
