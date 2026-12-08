package com.projectflow.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "pull_request_links")
public class PullRequestLink {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;

    @Enumerated(EnumType.STRING)
    @Column(name = "provider", nullable = false, length = 30)
    private GitProvider provider;

    @Column(name = "repo", nullable = false, length = 255)
    private String repo;

    @Column(name = "pr_number", nullable = false)
    private long number;

    @Column(name = "url", nullable = false, length = 1000)
    private String url;

    @Column(name = "title", nullable = false, length = 500)
    private String title;

    /** OPEN, MERGED or CLOSED. */
    @Column(name = "state", nullable = false, length = 20)
    private String state;

    @Column(name = "last_event_at", nullable = false)
    private Instant lastEventAt;

    public PullRequestLink() {
    }

    public PullRequestLink(Task task, GitProvider provider, String repo, long number) {
        this.task = task;
        this.provider = provider;
        this.repo = repo;
        this.number = number;
    }

    public Long getId() { return id; }
    public Task getTask() { return task; }
    public GitProvider getProvider() { return provider; }
    public String getRepo() { return repo; }
    public long getNumber() { return number; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public Instant getLastEventAt() { return lastEventAt; }
    public void setLastEventAt(Instant lastEventAt) { this.lastEventAt = lastEventAt; }
}
