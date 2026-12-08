package com.projectflow.integration;

import com.projectflow.domain.GitProvider;
import com.projectflow.domain.PullRequestAction;
import com.projectflow.domain.PullRequestEvent;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

import static com.projectflow.integration.JsonSupport.clip;
import static com.projectflow.integration.JsonSupport.text;

@Component
public class GitLabParser implements PullRequestEventParser {

    @Override
    public GitProvider provider() {
        return GitProvider.GITLAB;
    }

    /** GitLab has no HMAC: it echoes the configured secret token in X-Gitlab-Token. */
    @Override
    public boolean verify(Map<String, String> headers, byte[] body, String secret) {
        return SignatureUtil.constantTimeEquals(headers.get("x-gitlab-token"), secret);
    }

    @Override
    public Optional<PullRequestEvent> parse(Map<String, String> headers, byte[] body) {
        if (!"Merge Request Hook".equals(headers.get("x-gitlab-event"))) {
            return Optional.empty();
        }
        return JsonSupport.read(body).flatMap(json -> {
            JsonNode mr = json.get("object_attributes");
            if (mr == null || !mr.isObject()) {
                return Optional.empty();
            }
            PullRequestAction action = switch (text(mr, "action")) {
                case "open" -> PullRequestAction.OPENED;
                case "reopen" -> PullRequestAction.REOPENED;
                case "update" -> PullRequestAction.UPDATED;
                case "merge" -> PullRequestAction.MERGED;
                case "close" -> PullRequestAction.CLOSED;
                default -> null;
            };
            if (action == null) {
                return Optional.empty();
            }
            String delivery = headers.get("idempotency-key");
            if (delivery == null || delivery.isBlank()) {
                delivery = SignatureUtil.sha256Hex(body);
            }
            return Optional.of(new PullRequestEvent(provider(), clip(delivery, 128), action,
                    clip(text(json, "project", "path_with_namespace"), 255),
                    mr.path("iid").asLong(),
                    clip(text(mr, "title"), 500),
                    clip(text(mr, "url"), 1000),
                    text(mr, "source_branch"),
                    text(mr, "target_branch"),
                    text(mr, "description")));
        });
    }
}
