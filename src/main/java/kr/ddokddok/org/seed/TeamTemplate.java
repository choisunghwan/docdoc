package kr.ddokddok.org.seed;

import java.util.List;
import kr.ddokddok.org.Team;

public record TeamTemplate(
        String name,
        String icon,
        String description,
        Team.ReferenceScope referenceScope,
        List<AgentTemplate> agents
) {
}
