package kr.ddokddok.audit;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import kr.ddokddok.audit.rule.ValidationRule;
import kr.ddokddok.deliverable.Deliverable;
import kr.ddokddok.deliverable.DeliverableRepository;
import kr.ddokddok.index.IdOccurrence;
import kr.ddokddok.index.IdOccurrenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * ID 인덱스를 참조 그래프로 구성해 등록된 모든 ValidationRule을 실행하고,
 * 100점 만점 감리 점수를 매긴다. 새 규칙은 ValidationRule 빈만 추가하면 자동으로 반영된다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuditService {

    private static final int CRITICAL_PENALTY = 10;
    private static final int WARNING_PENALTY = 3;

    private final IdOccurrenceRepository idOccurrenceRepository;
    private final DeliverableRepository deliverableRepository;
    private final List<ValidationRule> rules;
    private final AuditProperties properties;

    public AuditReport auditProject(UUID projectId) {
        return audit(idOccurrenceRepository.findByProjectId(projectId));
    }

    public AuditReport auditTeam(UUID teamId) {
        return audit(idOccurrenceRepository.findByTeamId(teamId));
    }

    private AuditReport audit(List<IdOccurrence> occurrences) {
        Map<UUID, String> filenames = deliverableRepository
                .findAllById(occurrences.stream().map(IdOccurrence::getDeliverableId).distinct().toList())
                .stream()
                .collect(Collectors.toMap(Deliverable::getId, Deliverable::getOriginalFilename));

        ValidationContext context = ValidationContext.of(occurrences, filenames);

        List<ValidationFinding> findings = new ArrayList<>();
        for (ValidationRule rule : rules) {
            findings.addAll(rule.evaluate(context));
        }
        findings.sort(Comparator.comparing(ValidationFinding::severity));

        int criticalCount = (int) findings.stream().filter(f -> f.severity() == Severity.CRITICAL).count();
        int warningCount = (int) findings.stream().filter(f -> f.severity() == Severity.WARNING).count();
        int score = Math.max(0, 100 - criticalCount * CRITICAL_PENALTY - warningCount * WARNING_PENALTY);

        return new AuditReport(
                score,
                criticalCount,
                warningCount,
                context.distinctIdValuesOfAny(properties.requirementIdTypesOrDefault()).size(),
                context.distinctIdValuesOfAny(properties.interfaceIdTypesOrDefault()).size(),
                context.distinctIdValuesOfAny(properties.testCaseIdTypesOrDefault()).size(),
                findings,
                Instant.now()
        );
    }
}
