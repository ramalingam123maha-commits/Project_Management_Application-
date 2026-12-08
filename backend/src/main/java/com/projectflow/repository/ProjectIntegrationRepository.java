package com.projectflow.repository;

import com.projectflow.domain.GitProvider;
import com.projectflow.domain.ProjectIntegration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectIntegrationRepository extends JpaRepository<ProjectIntegration, Long> {

    Optional<ProjectIntegration> findByProjectIdAndProvider(Long projectId, GitProvider provider);

    List<ProjectIntegration> findAllByProjectId(Long projectId);
}
