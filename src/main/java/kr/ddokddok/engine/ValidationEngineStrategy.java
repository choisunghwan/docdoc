package kr.ddokddok.engine;

import java.util.List;
import kr.ddokddok.audit.AuditReport;
import kr.ddokddok.audit.AuditService;
import kr.ddokddok.audit.ValidationFinding;
import kr.ddokddok.llm.LlmClient;
import kr.ddokddok.org.Agent;
import kr.ddokddok.org.Team;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * VALIDATION_ENGINE 전략: 규칙 기반 추적성 검증 결과(AuditReport)만을 근거로 답한다.
 * 감리관/산출물 관리자가 쓰며, 검증 엔진이 제공한 결과 밖의 내용은 추정하지 않는다.
 */
@Component
@RequiredArgsConstructor
public class ValidationEngineStrategy implements AgentResponseStrategy {

    private static final int MAX_FINDINGS_IN_PROMPT = 30;
    private static final String NO_DATA_MESSAGE =
            "아직 검증할 산출물이 인덱싱되어 있지 않습니다. 산출물을 업로드한 뒤 다시 시도해 주세요.";
    private static final String GROUNDING_INSTRUCTION = """


            아래 [감리 결과]에 있는 내용만 근거로 답하라. 감리 결과에 없는 내용은 추측하지 말고
            결과에 없다고 답하라.""";

    private final AuditService auditService;
    private final LlmClient llmClient;

    @Override
    public Agent.DataSourceStrategy supports() {
        return Agent.DataSourceStrategy.VALIDATION_ENGINE;
    }

    @Override
    public AgentAnswer answer(Agent agent, Team team, String question) {
        AuditReport report = team.getReferenceScope() == Team.ReferenceScope.ALL_TEAMS
                ? auditService.auditProject(team.getProjectId())
                : auditService.auditTeam(team.getId());

        if (report.requirementCount() == 0 && report.interfaceCount() == 0 && report.testCaseCount() == 0) {
            return AgentAnswer.withoutSources(NO_DATA_MESSAGE);
        }

        String systemPrompt = agent.getSystemPrompt() + GROUNDING_INSTRUCTION;
        String userPrompt = "[감리 결과]\n" + buildReportBlock(report) + "\n\n[질문]\n" + question;
        String answer = llmClient.ask(systemPrompt, userPrompt);

        List<SourceReference> sources = report.findings().stream()
                .flatMap(f -> f.relatedFilenames().stream())
                .distinct()
                .map(filename -> new SourceReference(null, filename, null))
                .toList();
        return new AgentAnswer(answer, sources);
    }

    private static String buildReportBlock(AuditReport report) {
        StringBuilder builder = new StringBuilder();
        builder.append("감리 점수: ").append(report.score()).append("/100\n")
                .append("치명 이슈 ").append(report.criticalCount()).append("건, 경고 ").append(report.warningCount()).append("건\n")
                .append("검증 대상: 요구사항 ").append(report.requirementCount())
                .append("건, 인터페이스 ").append(report.interfaceCount())
                .append("건, 테스트케이스 ").append(report.testCaseCount()).append("건\n\n");

        if (report.findings().isEmpty()) {
            builder.append("발견된 문제 없음.\n");
            return builder.toString();
        }

        builder.append("발견된 문제:\n");
        List<ValidationFinding> findings = report.findings();
        int shown = Math.min(findings.size(), MAX_FINDINGS_IN_PROMPT);
        for (int i = 0; i < shown; i++) {
            ValidationFinding finding = findings.get(i);
            builder.append(i + 1).append(". [").append(finding.severity()).append("] ").append(finding.message());
            if (!finding.relatedFilenames().isEmpty()) {
                builder.append(" (파일: ").append(String.join(", ", finding.relatedFilenames())).append(")");
            }
            builder.append('\n');
        }
        if (findings.size() > shown) {
            builder.append("...(외 ").append(findings.size() - shown).append("건 더 있음)\n");
        }
        return builder.toString();
    }
}
