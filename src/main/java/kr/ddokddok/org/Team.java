package kr.ddokddok.org;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import kr.ddokddok.common.BaseTimeEntity;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

/**
 * 프로젝트 하위 조직. 소속 비서들이 참조할 수 있는 산출물 범위(referenceScope)를 결정한다.
 * 팀은 데이터로만 정의되며, 새 팀을 추가해도 코드 수정이 필요 없다.
 */
@Entity
@Table(name = "teams")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Team extends BaseTimeEntity {

    /**
     * TEAM_ONLY: 자기 팀 산출물만 참조. ALL_TEAMS: 프로젝트 전체 산출물 참조(예: 사업관리팀).
     */
    public enum ReferenceScope {
        TEAM_ONLY,
        ALL_TEAMS
    }

    @Id
    @UuidGenerator
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "project_id", nullable = false, updatable = false)
    private UUID projectId;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "icon", length = 16)
    private String icon;

    @Column(name = "description")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "reference_scope", nullable = false, length = 20)
    private ReferenceScope referenceScope;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    public Team(UUID projectId, String name, String icon, String description,
                ReferenceScope referenceScope, int sortOrder) {
        this.projectId = projectId;
        this.name = name;
        this.icon = icon;
        this.description = description;
        this.referenceScope = referenceScope == null ? ReferenceScope.TEAM_ONLY : referenceScope;
        this.sortOrder = sortOrder;
    }

    public void update(String name, String icon, String description, ReferenceScope referenceScope) {
        this.name = name;
        this.icon = icon;
        this.description = description;
        if (referenceScope != null) {
            this.referenceScope = referenceScope;
        }
    }
}
