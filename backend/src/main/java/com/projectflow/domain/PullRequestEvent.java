package com.projectflow.domain;

/** Provider-independent view of a pull request webhook delivery. */
public record PullRequestEvent(
        GitProvider provider,
        String deliveryId,
        PullRequestAction action,
        String repo,
        long number,
        String title,
        String url,
        String sourceBranch,
        String targetBranch,
        String body) {
}
