package com.projectflow.integration;

import com.projectflow.domain.GitProvider;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class GitHubParser extends GitHubStyleParser {

    @Override
    public GitProvider provider() {
        return GitProvider.GITHUB;
    }

    @Override
    String eventHeader() {
        return "x-github-event";
    }

    @Override
    String deliveryHeader() {
        return "x-github-delivery";
    }

    @Override
    public boolean verify(Map<String, String> headers, byte[] body, String secret) {
        return SignatureUtil.verifyHmac(headers.get("x-hub-signature-256"), "sha256=", secret, body);
    }
}
