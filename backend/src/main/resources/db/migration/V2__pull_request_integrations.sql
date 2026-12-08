-- Pull request automation: per-project provider integrations, PR links, webhook idempotency.
-- Automation comments have no human author, so task_comments.author_id becomes nullable.

ALTER TABLE task_comments MODIFY COLUMN author_id BIGINT NULL;

CREATE TABLE project_integrations (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id       BIGINT       NOT NULL,
    provider         VARCHAR(30)  NOT NULL,
    secret_encrypted VARCHAR(512) NOT NULL,
    enabled          BOOLEAN      NOT NULL DEFAULT TRUE,
    task_key_prefix  VARCHAR(20)  NOT NULL DEFAULT 'PF',
    on_open          BOOLEAN      NOT NULL DEFAULT TRUE,
    on_merge         BOOLEAN      NOT NULL DEFAULT TRUE,
    on_close         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_integration_project_provider UNIQUE (project_id, provider),
    CONSTRAINT fk_integration_project
        FOREIGN KEY (project_id) REFERENCES projects (id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE pull_request_links (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    task_id       BIGINT       NOT NULL,
    provider      VARCHAR(30)  NOT NULL,
    repo          VARCHAR(255) NOT NULL,
    pr_number     BIGINT       NOT NULL,
    url           VARCHAR(1000) NOT NULL,
    title         VARCHAR(500) NOT NULL,
    state         VARCHAR(20)  NOT NULL,
    last_event_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_pr_link UNIQUE (task_id, provider, repo, pr_number),
    CONSTRAINT fk_pr_link_task
        FOREIGN KEY (task_id) REFERENCES tasks (id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE webhook_deliveries (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id  BIGINT       NOT NULL,
    provider    VARCHAR(30)  NOT NULL,
    delivery_id VARCHAR(128) NOT NULL,
    received_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_delivery UNIQUE (project_id, provider, delivery_id),
    CONSTRAINT fk_delivery_project
        FOREIGN KEY (project_id) REFERENCES projects (id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
