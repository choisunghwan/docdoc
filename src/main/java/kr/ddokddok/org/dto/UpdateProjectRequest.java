package kr.ddokddok.org.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateProjectRequest(
        @NotBlank String name,
        String description
) {
}
