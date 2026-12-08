package com.projectflow.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.projectflow.domain.GitProvider;
import com.projectflow.domain.PullRequestAction;
import com.projectflow.domain.PullRequestEvent;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

import static com.projectflow.integration.JsonSupport.clip;
import static com.projectflow.integration.JsonSupport.text;

/** Bitbucket Cloud only (Server/Data Center uses different headers and payloads). */
@Component
public class BitbucketParser implements PullRequestEventParser {

    @Override
    public GitProvider provider() {
        return GitProvider.BITBUCKET;
    }

    @Override
    public boolean verify(Map<String, String> headers, byte[] body, String secret) {
        return SignatureUtil.verifyHmac(headers.get("x-hub-signature"), "sha256=", secret, body);
    }

    @Override
    public Optional<PullRequestEvent> parse(Map<String, String> headers, byte[] body) {
        String key = headers.get("x-event-key");
        PullRequestAction action = key == null ? null : switch (key) {
            case "pullrequest:created" -> PullRequestAction.OPENED;
            case "pullrequest:updated" -> PullRequestAction.UPDATED;
            case "pullrequest:fulfilled" -> PullRequestAction.MERGED;
            case "pullrequest:rejected" -> PullRequestAction.CLOSED;
            default -> null;
        };
        if (action == null) {
            return Optional.empty();
        }
        return JsonSupport.read(body).flatMap(json -> {
            JsonNode pr = json.get("pullrequest");
            if (pr == null || !pr.isObject()) {
                return Optional.empty();
            }
            String delivery = headers.get("x-request-uuid");
            if (delivery == null || delivery.isBlank()) {
                delivery = SignatureUtil.sha256Hex(body);
            }
            return Optional.of(new PullRequestEvent(provider(), clip(delivery, 128), action,
                    clip(text(json, "repository", "full_name"), 255),
                    pr.path("id").asLong(),
                    clip(text(pr, "title"), 500),
                    clip(text(pr, "links", "html", "href"), 1000),
                    text(pr, "source", "branch", "name"),
                    text(pr, "destination", "branch", "name"),
                    text(pr, "description")));
        });
    }
}
