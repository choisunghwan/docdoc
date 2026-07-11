package kr.ddokddok.org.dto;

import jakarta.validation.constraints.NotBlank;
import kr.ddokddok.org.Team;

public record UpdateTeamRequest(
        @NotBlank String name,
        String icon,
        String description,
        Team.ReferenceScope referenceScope
) {
}
