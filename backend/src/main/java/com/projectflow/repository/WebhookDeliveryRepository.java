package com.projectflow.repository;

import com.projectflow.domain.GitProvider;
import com.projectflow.domain.WebhookDelivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WebhookDeliveryRepository extends JpaRepository<WebhookDelivery, Long> {

    boolean existsByProjectIdAndProviderAndDeliveryId(Long projectId, GitProvider provider, String deliveryId);
}
