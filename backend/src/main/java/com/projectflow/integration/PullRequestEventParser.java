package com.projectflow.integration;

import com.projectflow.domain.GitProvider;
import com.projectflow.domain.PullRequestEvent;

import java.util.Map;
import java.util.Optional;

/** Verifies and parses one provider's pull request webhook. Header names are passed lower-cased. */
public interface PullRequestEventParser {

    GitProvider provider();

    /** Checks the signature/token against the raw request bytes. */
    boolean verify(Map<String, String> headers, byte[] body, String secret);

    /** Returns empty for events that are not pull request events this app reacts to. */
    Optional<PullRequestEvent> parse(Map<String, String> headers, byte[] body);
}
