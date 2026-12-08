package com.projectflow.controller;

import com.projectflow.domain.GitProvider;
import com.projectflow.domain.ProjectIntegration;
import com.projectflow.domain.PullRequestEvent;
import com.projectflow.integration.PullRequestEventParser;
import com.projectflow.integration.SecretCipher;
import com.projectflow.repository.ProjectIntegrationRepository;
import com.projectflow.service.PullRequestAutomationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Public endpoint called by Git providers. Authenticity is proven by the per-project secret
 * (HMAC signature or token), checked against the raw body before anything is parsed.
 */
@RestController
@RequestMapping("/api/webhooks")
public class WebhookController {

    private final Map<GitProvider, PullRequestEventParser> parsers = new EnumMap<>(GitProvider.class);
    private final ProjectIntegrationRepository integrations;
    private final SecretCipher cipher;
    private final PullRequestAutomationService automation;
    private final int maxBodyBytes;

    public WebhookController(List<PullRequestEventParser> parserList,
                             ProjectIntegrationRepository integrations,
                             SecretCipher cipher,
                             PullRequestAutomationService automation,
                             @Value("${app.webhooks.max-body-bytes:1048576}") int maxBodyBytes) {
        parserList.forEach(p -> parsers.put(p.provider(), p));
        this.integrations = integrations;
        this.cipher = cipher;
        this.automation = automation;
        this.maxBodyBytes = maxBodyBytes;
    }

    @PostMapping("/{provider}/{projectId}")
    public ResponseEntity<Map<String, String>> receive(@PathVariable String provider,
                                                       @PathVariable Long projectId,
                                                       @RequestBody byte[] body,
                                                       HttpServletRequest request) {
        Optional<GitProvider> gitProvider = GitProvider.fromPath(provider);
        Optional<ProjectIntegration> integration = gitProvider.flatMap(p -> integrations.findByProjectIdAndProvider(projectId, p))
                .filter(ProjectIntegration::isEnabled);
        if (integration.isEmpty()) {
            return reply(HttpStatus.NOT_FOUND, "Not found");
        }
        if (body.length > maxBodyBytes) {
            return reply(HttpStatus.PAYLOAD_TOO_LARGE, "Payload too large");
        }
        PullRequestEventParser parser = parsers.get(gitProvider.get());
        Map<String, String> headers = headers(request);
        if (!parser.verify(headers, body, cipher.decrypt(integration.get().getSecretEncrypted()))) {
            return reply(HttpStatus.UNAUTHORIZED, "Invalid signature");
        }
        Optional<PullRequestEvent> event = parser.parse(headers, body);
        if (event.isEmpty()) {
            return reply(HttpStatus.OK, "ignored");
        }
        boolean processed = automation.handle(integration.get(), event.get());
        return reply(processed ? HttpStatus.ACCEPTED : HttpStatus.OK, processed ? "processed" : "duplicate");
    }

    private static Map<String, String> headers(HttpServletRequest request) {
        Map<String, String> map = new HashMap<>();
        for (String name : Collections.list(request.getHeaderNames())) {
            map.put(name.toLowerCase(Locale.ROOT), request.getHeader(name));
        }
        return map;
    }

    private static ResponseEntity<Map<String, String>> reply(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("status", message));
    }
}
