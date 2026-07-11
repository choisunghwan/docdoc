package kr.ddokddok.audit;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 감리 규칙이 "요구사항", "화면"처럼 취급할 ID 타입 목록. 프로젝트마다 REQ 대신 SFR처럼
 * 다른 이름을 쓸 수 있으므로 코드에 "REQ"를 하드코딩하지 않고 설정으로 뺐다.
 */
@ConfigurationProperties(prefix = "ddokddok.audit")
public record AuditProperties(
        List<String> requirementIdTypes,
        List<String> screenIdTypes,
        List<String> tableIdTypes,
        List<String> interfaceIdTypes,
        List<String> testCaseIdTypes
) {
    public List<String> requirementIdTypesOrDefault() {
        return requirementIdTypes == null ? List.of("REQ") : requirementIdTypes;
    }

    public List<String> screenIdTypesOrDefault() {
        return screenIdTypes == null ? List.of("SCR") : screenIdTypes;
    }

    public List<String> tableIdTypesOrDefault() {
        return tableIdTypes == null ? List.of("TBL") : tableIdTypes;
    }

    public List<String> interfaceIdTypesOrDefault() {
        return interfaceIdTypes == null ? List.of("IF") : interfaceIdTypes;
    }

    public List<String> testCaseIdTypesOrDefault() {
        return testCaseIdTypes == null ? List.of("TC") : testCaseIdTypes;
    }
}
