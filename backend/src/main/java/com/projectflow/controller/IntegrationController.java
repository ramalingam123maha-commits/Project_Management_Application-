package com.projectflow.controller;

import com.projectflow.domain.GitProvider;
import com.projectflow.dto.integration.IntegrationRequest;
import com.projectflow.dto.integration.IntegrationResponse;
import com.projectflow.exception.ResourceNotFoundException;
import com.projectflow.security.UserPrincipal;
import com.projectflow.service.IntegrationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/integrations")
public class IntegrationController {

    private final IntegrationService service;

    public IntegrationController(IntegrationService service) {
        this.service = service;
    }

    @GetMapping
    public List<IntegrationResponse> list(@PathVariable Long projectId, @AuthenticationPrincipal UserPrincipal principal) {
        return service.list(projectId, principal);
    }

    @PutMapping("/{provider}")
    public IntegrationResponse upsert(@PathVariable Long projectId, @PathVariable String provider,
                                      @Valid @RequestBody IntegrationRequest request,
                                      @AuthenticationPrincipal UserPrincipal principal) {
        return service.upsert(projectId, parse(provider), request, principal);
    }

    @PostMapping("/{provider}/rotate-secret")
    public IntegrationResponse rotate(@PathVariable Long projectId, @PathVariable String provider,
                                      @AuthenticationPrincipal UserPrincipal principal) {
        return service.rotateSecret(projectId, parse(provider), principal);
    }

    @DeleteMapping("/{provider}")
    public ResponseEntity<Void> delete(@PathVariable Long projectId, @PathVariable String provider,
                                       @AuthenticationPrincipal UserPrincipal principal) {
        service.delete(projectId, parse(provider), principal);
        return ResponseEntity.noContent().build();
    }

    private GitProvider parse(String provider) {
        return GitProvider.fromPath(provider).orElseThrow(() -> new ResourceNotFoundException("Unknown provider"));
    }
}
