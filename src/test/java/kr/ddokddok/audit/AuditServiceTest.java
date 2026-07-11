package kr.ddokddok.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;
import kr.ddokddok.audit.rule.InterfaceUsageRule;
import kr.ddokddok.audit.rule.RequirementMappingRule;
import kr.ddokddok.audit.rule.TestCaseScreenRule;
import kr.ddokddok.audit.rule.TestCoverageRule;
import kr.ddokddok.audit.rule.ValidationRule;
import kr.ddokddok.deliverable.DeliverableRepository;
import kr.ddokddok.index.IdOccurrence;
import kr.ddokddok.index.IdOccurrenceRepository;
import org.junit.jupiter.api.Test;

class AuditServiceTest {

    private static final AuditProperties DEFAULT_PROPERTIES = new AuditProperties(null, null, null, null, null);

    private static List<ValidationRule> defaultRules() {
        return List.of(
                new RequirementMappingRule(DEFAULT_PROPERTIES), new TestCoverageRule(DEFAULT_PROPERTIES),
                new InterfaceUsageRule(DEFAULT_PROPERTIES), new TestCaseScreenRule(DEFAULT_PROPERTIES));
    }

    @Test
    void auditProject_appliesAllRules_andComputesScore() {
        IdOccurrenceRepository idOccurrenceRepository = mock(IdOccurrenceRepository.class);
        DeliverableRepository deliverableRepository = mock(DeliverableRepository.class);

        UUID projectId = UUID.randomUUID();
        UUID teamId = UUID.randomUUID();
        UUID deliverableId = UUID.randomUUID();

        List<IdOccurrence> occurrences = List.of(
                new IdOccurrence(deliverableId, teamId, projectId, "REQ", "REQ-101", "s", 0),
                new IdOccurrence(deliverableId, teamId, projectId, "SCR", "SCR-201", "s", 0),
                new IdOccurrence(deliverableId, teamId, projectId, "TC", "TC-001", "s", 0),
                new IdOccurrence(deliverableId, teamId, projectId, "REQ", "REQ-102", "s", 1),
                new IdOccurrence(deliverableId, teamId, projectId, "IF", "IF-003", "s", 2)
        );
        when(idOccurrenceRepository.findByProjectId(projectId)).thenReturn(occurrences);
        when(deliverableRepository.findAllById(any())).thenReturn(List.of());

        AuditService auditService = new AuditService(
                idOccurrenceRepository, deliverableRepository, defaultRules(), DEFAULT_PROPERTIES);

        AuditReport report = auditService.auditProject(projectId);

        // REQ-102는 화면/테이블 매핑도 없고(치명 1건) 테스트케이스도 없음(경고 1건),
        // IF-003은 사용하는 화면이 없음(경고 1건). REQ-101/SCR-201/TC-001은 서로 얽혀 있어 문제 없음.
        assertThat(report.criticalCount()).isEqualTo(1);
        assertThat(report.warningCount()).isEqualTo(2);
        assertThat(report.score()).isEqualTo(100 - 10 - 3 * 2);
        assertThat(report.requirementCount()).isEqualTo(2);
        assertThat(report.interfaceCount()).isEqualTo(1);
        assertThat(report.testCaseCount()).isEqualTo(1);
        assertThat(report.findings()).hasSize(3);
        assertThat(report.findings().get(0).severity()).isEqualTo(Severity.CRITICAL);
    }

    @Test
    void auditProject_withNoIssues_scoresFullMarks() {
        IdOccurrenceRepository idOccurrenceRepository = mock(IdOccurrenceRepository.class);
        DeliverableRepository deliverableRepository = mock(DeliverableRepository.class);

        UUID projectId = UUID.randomUUID();
        UUID teamId = UUID.randomUUID();
        UUID deliverableId = UUID.randomUUID();

        List<IdOccurrence> occurrences = List.of(
                new IdOccurrence(deliverableId, teamId, projectId, "REQ", "REQ-101", "s", 0),
                new IdOccurrence(deliverableId, teamId, projectId, "SCR", "SCR-201", "s", 0),
                new IdOccurrence(deliverableId, teamId, projectId, "TC", "TC-001", "s", 0)
        );
        when(idOccurrenceRepository.findByProjectId(projectId)).thenReturn(occurrences);
        when(deliverableRepository.findAllById(any())).thenReturn(List.of());

        AuditService auditService = new AuditService(
                idOccurrenceRepository, deliverableRepository, defaultRules(), DEFAULT_PROPERTIES);

        AuditReport report = auditService.auditProject(projectId);

        assertThat(report.score()).isEqualTo(100);
        assertThat(report.findings()).isEmpty();
    }

    @Test
    void auditProject_treatsConfiguredAlternateRequirementType_asRequirement() {
        IdOccurrenceRepository idOccurrenceRepository = mock(IdOccurrenceRepository.class);
        DeliverableRepository deliverableRepository = mock(DeliverableRepository.class);

        UUID projectId = UUID.randomUUID();
        UUID teamId = UUID.randomUUID();
        UUID deliverableId = UUID.randomUUID();

        // 실제 사용자 데이터처럼 REQ 대신 SFR을 요구사항 ID로 씀.
        List<IdOccurrence> occurrences = List.of(
                new IdOccurrence(deliverableId, teamId, projectId, "SFR", "SFR-001", "s", 0)
        );
        when(idOccurrenceRepository.findByProjectId(projectId)).thenReturn(occurrences);
        when(deliverableRepository.findAllById(any())).thenReturn(List.of());

        AuditProperties properties = new AuditProperties(List.of("REQ", "SFR"), null, null, null, null);
        List<ValidationRule> rules = List.of(new RequirementMappingRule(properties));
        AuditService auditService = new AuditService(idOccurrenceRepository, deliverableRepository, rules, properties);

        AuditReport report = auditService.auditProject(projectId);

        assertThat(report.requirementCount()).isEqualTo(1);
        assertThat(report.criticalCount()).isEqualTo(1);
        assertThat(report.findings().get(0).idValue()).isEqualTo("SFR-001");
    }
}
