package kr.ddokddok.org.dto;

import jakarta.validation.constraints.NotBlank;

public record AskAgentRequest(@NotBlank String question) {
}
