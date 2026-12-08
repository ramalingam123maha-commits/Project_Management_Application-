package com.projectflow.dto.integration;

import com.projectflow.domain.GitProvider;

import java.time.Instant;

public record PullRequestLinkResponse(
        GitProvider provider,
        String repo,
        long number,
        String url,
        String title,
        String state,
        Instant lastEventAt) {
}
