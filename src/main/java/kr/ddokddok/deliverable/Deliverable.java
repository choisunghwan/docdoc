package kr.ddokddok.deliverable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import kr.ddokddok.common.BaseTimeEntity;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

/**
 * 업로드된 산출물 원본과 POI로 추출한 텍스트를 저장한다.
 * teamId가 이 산출물의 소속 팀을 결정하며, 비서는 이 값을 기준으로 참조 범위를 제한한다.
 */
@Entity
@Table(name = "deliverables")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Deliverable extends BaseTimeEntity {

    public enum FileType {
        DOCX, XLSX, PPTX, HWP, HWPX, PDF
    }

    public enum ExtractionStatus {
        SUCCESS, FAILED
    }

    public enum IndexingStatus {
        PENDING, INDEXED, FAILED
    }

    @Id
    @UuidGenerator
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "project_id", nullable = false, updatable = false)
    private UUID projectId;

    @Column(name = "team_id", nullable = false, updatable = false)
    private UUID teamId;

    @Column(name = "original_filename", nullable = false, length = 500)
    private String originalFilename;

    @Enumerated(EnumType.STRING)
    @Column(name = "file_type", nullable = false, length = 10)
    private FileType fileType;

    @Column(name = "stored_path", nullable = false, length = 1000)
    private String storedPath;

    @Column(name = "file_size_bytes", nullable = false)
    private long fileSizeBytes;

    @Enumerated(EnumType.STRING)
    @Column(name = "extraction_status", nullable = false, length = 10)
    private ExtractionStatus extractionStatus;

    @Column(name = "extraction_error")
    private String extractionError;

    @Column(name = "extracted_text")
    private String extractedText;

    @Enumerated(EnumType.STRING)
    @Column(name = "indexing_status", nullable = false, length = 10)
    private IndexingStatus indexingStatus = IndexingStatus.PENDING;

    @Column(name = "indexing_error")
    private String indexingError;

    @Column(name = "chunk_count", nullable = false)
    private int chunkCount;

    @Column(name = "uploaded_by")
    private UUID uploadedBy;

    @Column(name = "indexing_started_at")
    private Instant indexingStartedAt;

    public Deliverable(UUID projectId, UUID teamId, String originalFilename, FileType fileType,
                        String storedPath, long fileSizeBytes, ExtractionStatus extractionStatus,
                        String extractionError, String extractedText, UUID uploadedBy) {
        this.projectId = projectId;
        this.teamId = teamId;
        this.originalFilename = originalFilename;
        this.fileType = fileType;
        this.storedPath = storedPath;
        this.fileSizeBytes = fileSizeBytes;
        this.extractionStatus = extractionStatus;
        this.extractionError = extractionError;
        this.extractedText = extractedText;
        this.indexingStatus = IndexingStatus.PENDING;
        this.uploadedBy = uploadedBy;
        this.indexingStartedAt = Instant.now();
    }

    public void markIndexingPending() {
        this.indexingStatus = IndexingStatus.PENDING;
        this.indexingError = null;
        this.indexingStartedAt = Instant.now();
    }

    public void markIndexed(int chunkCount) {
        this.indexingStatus = IndexingStatus.INDEXED;
        this.chunkCount = chunkCount;
        this.indexingError = null;
    }

    public void markIndexingFailed(String errorMessage) {
        this.indexingStatus = IndexingStatus.FAILED;
        this.indexingError = errorMessage;
    }
}
