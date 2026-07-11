package kr.ddokddok.org.seed;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import java.io.IOException;
import java.io.InputStream;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/**
 * 프로젝트 생성 시 자동으로 만들어지는 기본 팀·비서 세트를
 * classpath:seed/default-org.yml 에서 읽어온다.
 * 새 팀/비서를 기본값에 추가하고 싶으면 이 YAML만 수정하면 되고 코드는 건드릴 필요가 없다.
 */
@Component
public class DefaultOrgTemplateLoader {

    private final DefaultOrgTemplate template;

    public DefaultOrgTemplateLoader(
            org.springframework.core.io.ResourceLoader resourceLoader) throws IOException {
        Resource resource = resourceLoader.getResource("classpath:seed/default-org.yml");
        ObjectMapper yamlMapper = new ObjectMapper(new YAMLFactory());
        try (InputStream inputStream = resource.getInputStream()) {
            this.template = yamlMapper.readValue(inputStream, DefaultOrgTemplate.class);
        }
    }

    public DefaultOrgTemplate get() {
        return template;
    }
}
