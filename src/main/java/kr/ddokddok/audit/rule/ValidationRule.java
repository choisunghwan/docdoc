package kr.ddokddok.audit.rule;

import java.util.List;
import kr.ddokddok.audit.ValidationContext;
import kr.ddokddok.audit.ValidationFinding;

/**
 * 추적성 검증 규칙 하나. 새 규칙을 추가하려면 이 인터페이스를 구현한 빈을 등록하기만 하면
 * AuditService가 자동으로 실행 목록에 포함시킨다(코드 수정 불필요).
 */
public interface ValidationRule {

    String ruleId();

    List<ValidationFinding> evaluate(ValidationContext context);
}
