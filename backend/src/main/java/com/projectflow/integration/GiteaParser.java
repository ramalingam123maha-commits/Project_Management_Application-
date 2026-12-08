package com.projectflow.integration;

import com.projectflow.domain.GitProvider;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class GiteaParser extends GitHubStyleParser {

    @Override
    public GitProvider provider() {
        return GitProvider.GITEA;
    }

    @Override
    String eventHeader() {
        return "x-gitea-event";
    }

    @Override
    String deliveryHeader() {
        return "x-gitea-delivery";
    }

    /** Gitea sends the bare hex HMAC-SHA256 in X-Gitea-Signature. */
    @Override
    public boolean verify(Map<String, String> headers, byte[] body, String secret) {
        return SignatureUtil.verifyHmac(headers.get("x-gitea-signature"), "", secret, body);
    }
}
