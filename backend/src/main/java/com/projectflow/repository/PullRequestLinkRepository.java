package com.projectflow.repository;

import com.projectflow.domain.GitProvider;
import com.projectflow.domain.PullRequestLink;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PullRequestLinkRepository extends JpaRepository<PullRequestLink, Long> {

    Optional<PullRequestLink> findByTaskIdAndProviderAndRepoAndNumber(Long taskId, GitProvider provider, String repo, long number);

    List<PullRequestLink> findAllByTaskIdOrderByLastEventAtDesc(Long taskId);
}
