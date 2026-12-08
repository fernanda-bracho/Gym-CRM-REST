package com.gymcrm.web.dto;

import jakarta.validation.constraints.NotNull;

import java.util.Set;

public record UpdateTrainersRequest(@NotNull Set<String> trainerUsernames) {
}