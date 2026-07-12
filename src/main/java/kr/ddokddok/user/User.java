package kr.ddokddok.user;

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

@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseTimeEntity {

    public enum Role {
        ADMIN, USER
    }

    @Id
    @UuidGenerator
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "email", nullable = false, unique = true, length = 200)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 10)
    private Role role;

    /**
     * 소속 부서(팀명). 프로젝트마다 새로 생성되는 팀이라도 이름이 같으면(예: "사업관리팀")
     * 그 팀의 산출물을 관리할 수 있다. ADMIN은 이 값과 무관하게 모든 팀을 관리한다.
     */
    @Column(name = "department", length = 100)
    private String department;

    public User(String email, String passwordHash, Role role, String department) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.department = department;
    }
}
