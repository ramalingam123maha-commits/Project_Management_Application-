package com.projectflow.dto.integration;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record IntegrationRequest(
        @NotNull Boolean enabled,
        @NotNull @Pattern(regexp = "^[A-Za-z][A-Za-z0-9]{0,19}$", message = "must be 1-20 letters/digits, starting with a letter")
        String taskKeyPrefix,
        @NotNull Boolean onOpen,
        @NotNull Boolean onMerge,
        @NotNull Boolean onClose) {
}
