package kr.ddokddok.audit;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import kr.ddokddok.index.IdOccurrence;

/** 테스트에서 ValidationContext를 손쉽게 만들기 위한 헬퍼. */
public final class ValidationContextTestSupport {

    public static final UUID TEAM_ID = UUID.randomUUID();
    public static final UUID PROJECT_ID = UUID.randomUUID();
    public static final UUID DELIVERABLE_1 = UUID.randomUUID();
    public static final UUID DELIVERABLE_2 = UUID.randomUUID();

    private ValidationContextTestSupport() {
    }

    public static IdOccurrence occurrence(UUID deliverableId, int chunkIndex, String idType, String idValue) {
        return new IdOccurrence(deliverableId, TEAM_ID, PROJECT_ID, idType, idValue, idType + "-snippet", chunkIndex);
    }

    public static ValidationContext contextOf(IdOccurrence... occurrences) {
        return ValidationContext.of(List.of(occurrences),
                Map.of(DELIVERABLE_1, "file1.docx", DELIVERABLE_2, "file2.xlsx"));
    }
}
