package com.projectflow.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "project_integrations")
public class ProjectIntegration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Enumerated(EnumType.STRING)
    @Column(name = "provider", nullable = false, length = 30)
    private GitProvider provider;

    /** AES-GCM encrypted shared secret (HMAC needs the plain value, so it cannot be hashed). */
    @Column(name = "secret_encrypted", nullable = false, length = 512)
    private String secretEncrypted;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "task_key_prefix", nullable = false, length = 20)
    private String taskKeyPrefix = "PF";

    @Column(name = "on_open", nullable = false)
    private boolean onOpen = true;

    @Column(name = "on_merge", nullable = false)
    private boolean onMerge = true;

    @Column(name = "on_close", nullable = false)
    private boolean onClose = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public ProjectIntegration() {
    }

    public ProjectIntegration(Project project, GitProvider provider, String secretEncrypted) {
        this.project = project;
        this.provider = provider;
        this.secretEncrypted = secretEncrypted;
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Project getProject() { return project; }
    public GitProvider getProvider() { return provider; }
    public String getSecretEncrypted() { return secretEncrypted; }
    public void setSecretEncrypted(String secretEncrypted) { this.secretEncrypted = secretEncrypted; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String getTaskKeyPrefix() { return taskKeyPrefix; }
    public void setTaskKeyPrefix(String taskKeyPrefix) { this.taskKeyPrefix = taskKeyPrefix; }
    public boolean isOnOpen() { return onOpen; }
    public void setOnOpen(boolean onOpen) { this.onOpen = onOpen; }
    public boolean isOnMerge() { return onMerge; }
    public void setOnMerge(boolean onMerge) { this.onMerge = onMerge; }
    public boolean isOnClose() { return onClose; }
    public void setOnClose(boolean onClose) { this.onClose = onClose; }
    public Instant getCreatedAt() { return createdAt; }
}
