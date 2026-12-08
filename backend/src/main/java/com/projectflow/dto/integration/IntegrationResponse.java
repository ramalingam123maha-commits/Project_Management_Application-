package com.projectflow.dto.integration;

import com.projectflow.domain.GitProvider;

import java.time.Instant;

/** {@code secret} is only set on creation and on rotation; it is never readable afterwards. */
public record IntegrationResponse(
        GitProvider provider,
        boolean enabled,
        String taskKeyPrefix,
        boolean onOpen,
        boolean onMerge,
        boolean onClose,
        String webhookPath,
        String secret,
        Instant createdAt) {
}
