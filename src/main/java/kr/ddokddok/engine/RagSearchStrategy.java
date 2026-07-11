package kr.ddokddok.engine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import kr.ddokddok.deliverable.Deliverable;
import kr.ddokddok.deliverable.DeliverableRepository;
import kr.ddokddok.embedding.EmbeddingClient;
import kr.ddokddok.index.ChromaClient;
import kr.ddokddok.index.ChromaProperties;
import kr.ddokddok.index.IdExtractor;
import kr.ddokddok.index.IdOccurrence;
import kr.ddokddok.index.IdOccurrenceRepository;
import kr.ddokddok.llm.LlmClient;
import kr.ddokddok.org.Agent;
import kr.ddokddok.org.Team;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * RAG_SEARCH 전략: ID 정확 매칭을 우선 적용하고, 이어서 팀 스코프 안에서 Chroma 의미 검색을 수행한다.
 * 근거로 삼을 청크를 하나도 못 찾으면 LLM을 호출하지 않고 "찾지 못했다"고 답해
 * 근거 없는 내용을 만들어내지 않는다(할루시네이션 방지).
 */
@Component
@RequiredArgsConstructor
public class RagSearchStrategy implements AgentResponseStrategy {

    private static final int TOP_K = 5;
    private static final String NO_CONTEXT_MESSAGE =
            "관련된 산출물을 찾지 못했습니다. 다른 키워드나 ID로 다시 질문해 주세요.";
    private static final String GROUNDING_INSTRUCTION = """


            아래 [참고 자료]에 있는 내용만 근거로 답하라. 참고 자료에 없는 내용은 추측하지 말고
            모른다고 답하라. 답변에서 근거로 사용한 자료의 파일명을 언급하라.""";

    private final IdExtractor idExtractor;
    private final IdOccurrenceRepository idOccurrenceRepository;
    private final DeliverableRepository deliverableRepository;
    private final EmbeddingClient embeddingClient;
    private final ChromaClient chromaClient;
    private final ChromaProperties chromaProperties;
    private final LlmClient llmClient;

    @Override
    public Agent.DataSourceStrategy supports() {
        return Agent.DataSourceStrategy.RAG_SEARCH;
    }

    @Override
    public AgentAnswer answer(Agent agent, Team team, String question) {
        // 같은 (deliverableId, chunkIndex) 청크가 ID매칭과 의미검색 양쪽에서 잡혀도 한 번만 쓰도록 dedup한다.
        Map<String, ContextChunk> chunksByKey = new LinkedHashMap<>();

        for (ContextChunk chunk : findByIdMatch(team, question)) {
            chunksByKey.putIfAbsent(chunk.key(), chunk);
        }
        for (ContextChunk chunk : findBySemanticSearch(team, question)) {
            chunksByKey.putIfAbsent(chunk.key(), chunk);
        }

        if (chunksByKey.isEmpty()) {
            return AgentAnswer.withoutSources(NO_CONTEXT_MESSAGE);
        }

        List<ContextChunk> chunks = new ArrayList<>(chunksByKey.values());
        String contextBlock = buildContextBlock(chunks);
        String systemPrompt = agent.getSystemPrompt() + GROUNDING_INSTRUCTION;
        String userPrompt = "[참고 자료]\n" + contextBlock + "\n\n[질문]\n" + question;

        String answer = llmClient.ask(systemPrompt, userPrompt);
        List<SourceReference> sources = chunks.stream()
                .map(c -> new SourceReference(c.deliverableId(), c.filename(), c.text()))
                .toList();
        return new AgentAnswer(answer, sources);
    }

    private List<ContextChunk> findByIdMatch(Team team, String question) {
        List<ContextChunk> results = new ArrayList<>();
        for (IdExtractor.Match match : idExtractor.extract(question)) {
            List<IdOccurrence> occurrences = team.getReferenceScope() == Team.ReferenceScope.ALL_TEAMS
                    ? idOccurrenceRepository.findByProjectIdAndIdValueOrderByCreatedAtDesc(team.getProjectId(), match.idValue())
                    : idOccurrenceRepository.findByTeamIdAndIdValueOrderByCreatedAtDesc(team.getId(), match.idValue());
            if (occurrences.isEmpty()) {
                continue;
            }
            Map<UUID, String> filenames = filenamesOf(occurrences.stream().map(IdOccurrence::getDeliverableId).toList());
            for (IdOccurrence occurrence : occurrences) {
                results.add(new ContextChunk(
                        occurrence.getDeliverableId(),
                        filenames.get(occurrence.getDeliverableId()),
                        occurrence.getChunkIndex(),
                        occurrence.getSnippet()
                ));
            }
        }
        return results;
    }

    private List<ContextChunk> findBySemanticSearch(Team team, String question) {
        float[] queryEmbedding = embeddingClient.embed(question);
        Map<String, Object> where = team.getReferenceScope() == Team.ReferenceScope.ALL_TEAMS
                ? Map.of("projectId", team.getProjectId().toString())
                : Map.of("teamId", team.getId().toString());

        List<ChromaClient.QueryMatch> matches = chromaClient.query(
                chromaProperties.deliverableCollectionName(), queryEmbedding, TOP_K, where);

        List<ContextChunk> results = new ArrayList<>();
        for (ChromaClient.QueryMatch match : matches) {
            Object deliverableIdValue = match.metadata().get("deliverableId");
            Object filenameValue = match.metadata().get("filename");
            Object chunkIndexValue = match.metadata().get("chunkIndex");
            if (deliverableIdValue == null || match.document() == null) {
                continue;
            }
            results.add(new ContextChunk(
                    UUID.fromString(deliverableIdValue.toString()),
                    filenameValue == null ? null : filenameValue.toString(),
                    chunkIndexValue == null ? -1 : Integer.parseInt(chunkIndexValue.toString()),
                    match.document()
            ));
        }
        return results;
    }

    private Map<UUID, String> filenamesOf(List<UUID> deliverableIds) {
        Map<UUID, String> result = new LinkedHashMap<>();
        for (Deliverable deliverable : deliverableRepository.findAllById(deliverableIds.stream().distinct().toList())) {
            result.put(deliverable.getId(), deliverable.getOriginalFilename());
        }
        return result;
    }

    private static String buildContextBlock(List<ContextChunk> chunks) {
        StringBuilder builder = new StringBuilder();
        int index = 1;
        for (ContextChunk chunk : chunks) {
            builder.append('[').append(index++).append("] ")
                    .append(chunk.filename() == null ? "(알 수 없는 파일)" : chunk.filename())
                    .append('\n')
                    .append(chunk.text())
                    .append("\n\n");
        }
        return builder.toString();
    }

    private record ContextChunk(UUID deliverableId, String filename, int chunkIndex, String text) {
        String key() {
            return deliverableId + "::" + chunkIndex;
        }
    }
}
