package kr.ddokddok.index;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

/**
 * 산출물 청크 안에서 발견된 산출물 ID(REQ-101 등)의 출처.
 * 연계 도우미의 ID 정확 매칭, 감리관의 추적성 검증(참조 그래프 구성)에 쓰인다.
 */
@Entity
@Table(name = "deliverable_id_occurrences")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class IdOccurrence {

    @Id
    @UuidGenerator
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "deliverable_id", nullable = false, updatable = false)
    private UUID deliverableId;

    @Column(name = "team_id", nullable = false, updatable = false)
    private UUID teamId;

    @Column(name = "project_id", nullable = false, updatable = false)
    private UUID projectId;

    @Column(name = "id_type", nullable = false, length = 20)
    private String idType;

    @Column(name = "id_value", nullable = false, length = 100)
    private String idValue;

    @Column(name = "snippet")
    private String snippet;

    @Column(name = "chunk_index", nullable = false)
    private int chunkIndex;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public IdOccurrence(UUID deliverableId, UUID teamId, UUID projectId, String idType, String idValue,
                         String snippet, int chunkIndex) {
        this.deliverableId = deliverableId;
        this.teamId = teamId;
        this.projectId = projectId;
        this.idType = idType;
        this.idValue = idValue;
        this.snippet = snippet;
        this.chunkIndex = chunkIndex;
    }
}
