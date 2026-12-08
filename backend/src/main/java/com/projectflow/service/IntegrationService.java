package com.projectflow.service;

import com.projectflow.domain.GitProvider;
import com.projectflow.domain.Project;
import com.projectflow.domain.ProjectIntegration;
import com.projectflow.dto.integration.IntegrationRequest;
import com.projectflow.dto.integration.IntegrationResponse;
import com.projectflow.exception.ResourceNotFoundException;
import com.projectflow.integration.SecretCipher;
import com.projectflow.repository.ProjectIntegrationRepository;
import com.projectflow.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;

/** Manage per-project Git provider integrations. Admin or the owning Project Manager only. */
@Service
public class IntegrationService {

    private final ProjectIntegrationRepository repository;
    private final ProjectService projectService;
    private final SecretCipher cipher;
    private final SecureRandom random = new SecureRandom();

    public IntegrationService(ProjectIntegrationRepository repository, ProjectService projectService, SecretCipher cipher) {
        this.repository = repository;
        this.projectService = projectService;
        this.cipher = cipher;
    }

    @Transactional(readOnly = true)
    public List<IntegrationResponse> list(Long projectId, UserPrincipal principal) {
        projectService.requireManage(projectId, principal);
        return repository.findAllByProjectId(projectId).stream().map(i -> toResponse(i, null)).toList();
    }

    @Transactional
    public IntegrationResponse upsert(Long projectId, GitProvider provider, IntegrationRequest request, UserPrincipal principal) {
        Project project = projectService.requireManage(projectId, principal);
        String newSecret = null;
        ProjectIntegration integration = repository.findByProjectIdAndProvider(projectId, provider).orElse(null);
        if (integration == null) {
            newSecret = generateSecret();
            integration = new ProjectIntegration(project, provider, cipher.encrypt(newSecret));
        }
        integration.setEnabled(request.enabled());
        integration.setTaskKeyPrefix(request.taskKeyPrefix());
        integration.setOnOpen(request.onOpen());
        integration.setOnMerge(request.onMerge());
        integration.setOnClose(request.onClose());
        return toResponse(repository.save(integration), newSecret);
    }

    @Transactional
    public IntegrationResponse rotateSecret(Long projectId, GitProvider provider, UserPrincipal principal) {
        projectService.requireManage(projectId, principal);
        ProjectIntegration integration = require(projectId, provider);
        String secret = generateSecret();
        integration.setSecretEncrypted(cipher.encrypt(secret));
        return toResponse(repository.save(integration), secret);
    }

    @Transactional
    public void delete(Long projectId, GitProvider provider, UserPrincipal principal) {
        projectService.requireManage(projectId, principal);
        repository.delete(require(projectId, provider));
    }

    private ProjectIntegration require(Long projectId, GitProvider provider) {
        return repository.findByProjectIdAndProvider(projectId, provider)
                .orElseThrow(() -> new ResourceNotFoundException("Integration not found"));
    }

    private String generateSecret() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private IntegrationResponse toResponse(ProjectIntegration i, String secret) {
        return new IntegrationResponse(i.getProvider(), i.isEnabled(), i.getTaskKeyPrefix(), i.isOnOpen(),
                i.isOnMerge(), i.isOnClose(),
                "/api/webhooks/" + i.getProvider().name().toLowerCase() + "/" + i.getProject().getId(),
                secret, i.getCreatedAt());
    }
}
