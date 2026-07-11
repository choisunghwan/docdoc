package kr.ddokddok.org;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import kr.ddokddok.common.BaseTimeEntity;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

/**
 * 팀에 소속된 AI 전문가. 자기 팀(또는 팀의 referenceScope에 따른) 산출물만 참조한다.
 * 비서는 데이터로만 정의되며, 새 비서를 추가해도 코드 수정이 필요 없다.
 */
@Entity
@Table(name = "agents")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Agent extends BaseTimeEntity {

    /**
     * 비서가 답변을 만들 때 사용하는 데이터 소스 전략.
     * RAG_SEARCH: 벡터 검색(+ID 정확매칭) 결과를 근거로 답변.
     * VALIDATION_ENGINE: 규칙 기반 정합성 검증 엔진 결과를 근거로 답변.
     * SUMMARY: 산출물 요약을 근거로 답변(제안서/온보딩 등).
     */
    public enum DataSourceStrategy {
        RAG_SEARCH,
        VALIDATION_ENGINE,
        SUMMARY
    }

    @Id
    @UuidGenerator
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "team_id", nullable = false, updatable = false)
    private UUID teamId;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "icon", length = 16)
    private String icon;

    @Column(name = "description")
    private String description;

    @Column(name = "system_prompt")
    private String systemPrompt;

    @Enumerated(EnumType.STRING)
    @Column(name = "data_source_strategy", nullable = false, length = 20)
    private DataSourceStrategy dataSourceStrategy;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "agent_suggested_questions", joinColumns = @JoinColumn(name = "agent_id"))
    @OrderColumn(name = "sort_order")
    @Column(name = "question", nullable = false)
    private List<String> suggestedQuestions = new ArrayList<>();

    public Agent(UUID teamId, String name, String icon, String description, String systemPrompt,
                 DataSourceStrategy dataSourceStrategy, int sortOrder, List<String> suggestedQuestions) {
        this.teamId = teamId;
        this.name = name;
        this.icon = icon;
        this.description = description;
        this.systemPrompt = systemPrompt;
        this.dataSourceStrategy = dataSourceStrategy == null ? DataSourceStrategy.RAG_SEARCH : dataSourceStrategy;
        this.sortOrder = sortOrder;
        if (suggestedQuestions != null) {
            this.suggestedQuestions = new ArrayList<>(suggestedQuestions);
        }
    }

    public void update(String name, String icon, String description, String systemPrompt,
                        DataSourceStrategy dataSourceStrategy, List<String> suggestedQuestions) {
        this.name = name;
        this.icon = icon;
        this.description = description;
        this.systemPrompt = systemPrompt;
        if (dataSourceStrategy != null) {
            this.dataSourceStrategy = dataSourceStrategy;
        }
        if (suggestedQuestions != null) {
            this.suggestedQuestions.clear();
            this.suggestedQuestions.addAll(suggestedQuestions);
        }
    }
}
