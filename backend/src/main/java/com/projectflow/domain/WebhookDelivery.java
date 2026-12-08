package com.projectflow.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "webhook_deliveries")
public class WebhookDelivery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Enumerated(EnumType.STRING)
    @Column(name = "provider", nullable = false, length = 30)
    private GitProvider provider;

    @Column(name = "delivery_id", nullable = false, length = 128)
    private String deliveryId;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt = Instant.now();

    public WebhookDelivery() {
    }

    public WebhookDelivery(Long projectId, GitProvider provider, String deliveryId) {
        this.projectId = projectId;
        this.provider = provider;
        this.deliveryId = deliveryId;
    }
}
