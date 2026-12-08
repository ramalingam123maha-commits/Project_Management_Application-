package com.projectflow.domain;

import java.util.Locale;
import java.util.Optional;

public enum GitProvider {
    GITHUB, GITLAB, GITEA, BITBUCKET;

    /** Parses the lower-case path segment used in webhook URLs. */
    public static Optional<GitProvider> fromPath(String value) {
        if (value == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(valueOf(value.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
