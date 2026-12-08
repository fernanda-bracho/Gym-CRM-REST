package com.gymcrm.web.dto;

import jakarta.validation.constraints.NotBlank;

public record TrainerUpdateRequest(
        @NotBlank String firstName,
        @NotBlank String lastName) {
}