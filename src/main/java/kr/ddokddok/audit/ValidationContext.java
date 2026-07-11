package kr.ddokddok.audit;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import kr.ddokddok.index.IdOccurrence;

/**
 * 검증 규칙들이 공통으로 쓰는, ID 인덱스로부터 미리 구성한 참조 그래프.
 * "같은 청크 안에 같이 등장한 ID들은 서로 관련 있다"는 것을 참조 관계의 기준으로 삼는다.
 */
public class ValidationContext {

    private final List<IdOccurrence> occurrences;
    private final Map<String, List<IdOccurrence>> occurrencesByChunk = new LinkedHashMap<>();
    private final Map<String, List<IdOccurrence>> occurrencesByIdValue = new LinkedHashMap<>();
    private final Map<UUID, String> filenamesByDeliverableId;

    private ValidationContext(List<IdOccurrence> occurrences, Map<UUID, String> filenamesByDeliverableId) {
        this.occurrences = occurrences;
        this.filenamesByDeliverableId = filenamesByDeliverableId;
        for (IdOccurrence occurrence : occurrences) {
            occurrencesByChunk.computeIfAbsent(chunkKey(occurrence), k -> new ArrayList<>()).add(occurrence);
            occurrencesByIdValue.computeIfAbsent(occurrence.getIdValue(), k -> new ArrayList<>()).add(occurrence);
        }
    }

    public static ValidationContext of(List<IdOccurrence> occurrences, Map<UUID, String> filenamesByDeliverableId) {
        return new ValidationContext(occurrences, filenamesByDeliverableId);
    }

    /** 특정 idType(REQ, SCR 등)으로 발견된, 서로 다른 idValue 목록(중복 제거). */
    public Set<String> distinctIdValuesOf(String idType) {
        Set<String> values = new LinkedHashSet<>();
        for (IdOccurrence occurrence : occurrences) {
            if (occurrence.getIdType().equals(idType)) {
                values.add(occurrence.getIdValue());
            }
        }
        return values;
    }

    /** 여러 idType을 "같은 성격의 ID"로 묶어서(예: REQ와 SFR 둘 다 요구사항) 조회한다. */
    public Set<String> distinctIdValuesOfAny(List<String> idTypes) {
        Set<String> values = new LinkedHashSet<>();
        for (String idType : idTypes) {
            values.addAll(distinctIdValuesOf(idType));
        }
        return values;
    }

    /** 이 idValue와 같은 청크에서 함께 발견된 적 있는 idType들의 idValue 목록. */
    public Set<String> coOccurringIdValues(String idValue, String otherIdType) {
        Set<String> result = new LinkedHashSet<>();
        for (IdOccurrence occurrence : occurrencesByIdValue.getOrDefault(idValue, List.of())) {
            for (IdOccurrence sameChunk : occurrencesByChunk.getOrDefault(chunkKey(occurrence), List.of())) {
                if (sameChunk.getIdType().equals(otherIdType)) {
                    result.add(sameChunk.getIdValue());
                }
            }
        }
        return result;
    }

    public boolean hasCoOccurrence(String idValue, String otherIdType) {
        return !coOccurringIdValues(idValue, otherIdType).isEmpty();
    }

    public boolean hasCoOccurrenceAny(String idValue, List<String> otherIdTypes) {
        for (String otherIdType : otherIdTypes) {
            if (hasCoOccurrence(idValue, otherIdType)) {
                return true;
            }
        }
        return false;
    }

    /** idValue가 실제로 어떤 idType(REQ, SFR 등)으로 인식됐는지. */
    public String typeOf(String idValue) {
        List<IdOccurrence> matches = occurrencesByIdValue.get(idValue);
        return matches == null || matches.isEmpty() ? null : matches.get(0).getIdType();
    }

    public List<String> filenamesOf(String idValue) {
        List<String> filenames = new ArrayList<>();
        for (IdOccurrence occurrence : occurrencesByIdValue.getOrDefault(idValue, List.of())) {
            String filename = filenamesByDeliverableId.get(occurrence.getDeliverableId());
            if (filename != null && !filenames.contains(filename)) {
                filenames.add(filename);
            }
        }
        return filenames;
    }

    private static String chunkKey(IdOccurrence occurrence) {
        return occurrence.getDeliverableId() + "::" + occurrence.getChunkIndex();
    }
}
