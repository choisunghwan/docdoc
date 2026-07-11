package kr.ddokddok.engine;

import java.util.List;
import kr.ddokddok.deliverable.Deliverable;
import kr.ddokddok.deliverable.DeliverableRepository;
import kr.ddokddok.llm.LlmClient;
import kr.ddokddok.org.Agent;
import kr.ddokddok.org.Team;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * SUMMARY 전략: 팀(또는 프로젝트 전체) 산출물 원문을 통째로 근거로 삼아 답한다.
 * 제안서 작성가, 온보딩 가이드처럼 여러 산출물을 종합해야 하는 비서에 쓰인다.
 */
@Component
@RequiredArgsConstructor
public class SummaryStrategy implements AgentResponseStrategy {

    private static final int MAX_DOCUMENTS = 6;
    private static final int MAX_CHARS_PER_DOCUMENT = 1500;
    private static final String NO_DELIVERABLES_MESSAGE = "아직 참조할 수 있는 산출물이 없습니다. 먼저 산출물을 업로드해 주세요.";
    private static final String GROUNDING_INSTRUCTION = """


            아래 [산출물 목록]에 있는 내용만 근거로 답하라. 산출물에 없는 내용은 추측하지 말고
            부족한 근거는 부족하다고 명시하라.""";

    private final DeliverableRepository deliverableRepository;
    private final LlmClient llmClient;

    @Override
    public Agent.DataSourceStrategy supports() {
        return Agent.DataSourceStrategy.SUMMARY;
    }

    @Override
    public AgentAnswer answer(Agent agent, Team team, String question) {
        List<Deliverable> deliverables = (team.getReferenceScope() == Team.ReferenceScope.ALL_TEAMS
                        ? deliverableRepository.findByProjectIdOrderByCreatedAtDesc(team.getProjectId())
                        : deliverableRepository.findByTeamIdOrderByCreatedAtDesc(team.getId()))
                .stream()
                .filter(d -> d.getExtractionStatus() == Deliverable.ExtractionStatus.SUCCESS)
                .limit(MAX_DOCUMENTS)
                .toList();

        if (deliverables.isEmpty()) {
            return AgentAnswer.withoutSources(NO_DELIVERABLES_MESSAGE);
        }

        StringBuilder combined = new StringBuilder();
        for (Deliverable deliverable : deliverables) {
            String text = deliverable.getExtractedText() == null ? "" : deliverable.getExtractedText();
            combined.append("### ").append(deliverable.getOriginalFilename()).append('\n')
                    .append(text.length() > MAX_CHARS_PER_DOCUMENT ? text.substring(0, MAX_CHARS_PER_DOCUMENT) + "…(생략)" : text)
                    .append("\n\n");
        }

        String systemPrompt = agent.getSystemPrompt() + GROUNDING_INSTRUCTION;
        String userPrompt = "[산출물 목록]\n" + combined + "\n\n[질문]\n" + question;
        String answer = llmClient.ask(systemPrompt, userPrompt);

        List<SourceReference> sources = deliverables.stream()
                .map(d -> new SourceReference(d.getId(), d.getOriginalFilename(), null))
                .toList();
        return new AgentAnswer(answer, sources);
    }
}
