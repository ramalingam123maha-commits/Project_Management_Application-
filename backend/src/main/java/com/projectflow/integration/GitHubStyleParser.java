package com.projectflow.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.projectflow.domain.PullRequestAction;
import com.projectflow.domain.PullRequestEvent;

import java.util.Map;
import java.util.Optional;

import static com.projectflow.integration.JsonSupport.clip;
import static com.projectflow.integration.JsonSupport.text;

/** GitHub and Gitea send the same pull_request payload shape; only the headers differ. */
abstract class GitHubStyleParser implements PullRequestEventParser {

    abstract String eventHeader();

    abstract String deliveryHeader();

    @Override
    public Optional<PullRequestEvent> parse(Map<String, String> headers, byte[] body) {
        if (!"pull_request".equals(headers.get(eventHeader()))) {
            return Optional.empty();
        }
        return JsonSupport.read(body).flatMap(json -> {
            JsonNode pr = json.get("pull_request");
            if (pr == null || !pr.isObject()) {
                return Optional.empty();
            }
            PullRequestAction action = switch (text(json, "action")) {
                case "opened" -> PullRequestAction.OPENED;
                case "reopened" -> PullRequestAction.REOPENED;
                case "ready_for_review" -> PullRequestAction.READY_FOR_REVIEW;
                case "synchronize", "synchronized" -> PullRequestAction.UPDATED;
                case "closed" -> pr.path("merged").asBoolean(false) ? PullRequestAction.MERGED : PullRequestAction.CLOSED;
                default -> null;
            };
            if (action == null) {
                return Optional.empty();
            }
            String delivery = headers.get(deliveryHeader());
            if (delivery == null || delivery.isBlank()) {
                delivery = SignatureUtil.sha256Hex(body);
            }
            return Optional.of(new PullRequestEvent(provider(), clip(delivery, 128), action,
                    clip(text(json, "repository", "full_name"), 255),
                    pr.path("number").asLong(),
                    clip(text(pr, "title"), 500),
                    clip(text(pr, "html_url"), 1000),
                    text(pr, "head", "ref"),
                    text(pr, "base", "ref"),
                    text(pr, "body")));
        });
    }
}
