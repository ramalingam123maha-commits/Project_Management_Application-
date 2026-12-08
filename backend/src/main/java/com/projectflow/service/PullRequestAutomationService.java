package com.projectflow.service;

import com.projectflow.domain.PullRequestAction;
import com.projectflow.domain.PullRequestEvent;
import com.projectflow.domain.PullRequestLink;
import com.projectflow.domain.ProjectIntegration;
import com.projectflow.domain.Task;
import com.projectflow.domain.TaskComment;
import com.projectflow.domain.TaskStatus;
import com.projectflow.domain.WebhookDelivery;
import com.projectflow.dto.integration.PullRequestLinkResponse;
import com.projectflow.integration.TaskReferenceExtractor;
import com.projectflow.repository.PullRequestLinkRepository;
import com.projectflow.repository.TaskCommentRepository;
import com.projectflow.repository.TaskRepository;
import com.projectflow.repository.WebhookDeliveryRepository;
import com.projectflow.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Applies pull request events to tasks of one project:
 * opened/reopened/ready -> IN_REVIEW, merged -> DONE, closed unmerged -> IN_PROGRESS (only from IN_REVIEW).
 * A DONE task never moves backwards. Replayed deliveries are ignored.
 */
@Service
public class PullRequestAutomationService {

    private final TaskReferenceExtractor extractor;
    private final TaskRepository taskRepository;
    private final PullRequestLinkRepository linkRepository;
    private final TaskCommentRepository commentRepository;
    private final WebhookDeliveryRepository deliveryRepository;
    private final TaskService taskService;

    public PullRequestAutomationService(TaskReferenceExtractor extractor,
                                        TaskRepository taskRepository,
                                        PullRequestLinkRepository linkRepository,
                                        TaskCommentRepository commentRepository,
                                        WebhookDeliveryRepository deliveryRepository,
                                        TaskService taskService) {
        this.extractor = extractor;
        this.taskRepository = taskRepository;
        this.linkRepository = linkRepository;
        this.commentRepository = commentRepository;
        this.deliveryRepository = deliveryRepository;
        this.taskService = taskService;
    }

    /** @return false when the delivery was already processed. */
    @Transactional
    public boolean handle(ProjectIntegration integration, PullRequestEvent event) {
        Long projectId = integration.getProject().getId();
        if (deliveryRepository.existsByProjectIdAndProviderAndDeliveryId(projectId, event.provider(), event.deliveryId())) {
            return false;
        }
        deliveryRepository.save(new WebhookDelivery(projectId, event.provider(), event.deliveryId()));

        for (Long taskId : extractor.extract(integration.getTaskKeyPrefix(), event.title(), event.sourceBranch(), event.body())) {
            // Only tasks of the project the webhook belongs to may be touched.
            Optional<Task> found = taskRepository.findById(taskId)
                    .filter(t -> t.getProject().getId().equals(projectId));
            found.ifPresent(task -> apply(integration, event, task));
        }
        return true;
    }

    private void apply(ProjectIntegration integration, PullRequestEvent event, Task task) {
        PullRequestLink link = linkRepository
                .findByTaskIdAndProviderAndRepoAndNumber(task.getId(), event.provider(), event.repo(), event.number())
                .orElse(null);
        boolean isNew = link == null;
        if (isNew) {
            link = new PullRequestLink(task, event.provider(), event.repo(), event.number());
        }
        link.setUrl(event.url());
        link.setTitle(event.title());
        link.setState(switch (event.action()) {
            case MERGED -> "MERGED";
            case CLOSED -> "CLOSED";
            default -> "OPEN";
        });
        link.setLastEventAt(Instant.now());
        linkRepository.save(link);

        TaskStatus before = task.getStatus();
        TaskStatus after = targetStatus(integration, event.action(), before);
        if (after != before) {
            task.setStatus(after);
            taskRepository.save(task);
        }
        if (isNew || after != before) {
            String note = event.provider() + " pull request #" + event.number() + " \"" + event.title() + "\" "
                    + describe(event.action())
                    + (after != before ? " - status changed from " + before + " to " + after : "")
                    + ". " + event.url();
            commentRepository.save(new TaskComment(task, null, note));
        }
    }

    private TaskStatus targetStatus(ProjectIntegration integration, PullRequestAction action, TaskStatus current) {
        if (current == TaskStatus.DONE) {
            return current;
        }
        return switch (action) {
            case OPENED, REOPENED, READY_FOR_REVIEW -> integration.isOnOpen() ? TaskStatus.IN_REVIEW : current;
            case MERGED -> integration.isOnMerge() ? TaskStatus.DONE : current;
            case CLOSED -> integration.isOnClose() && current == TaskStatus.IN_REVIEW ? TaskStatus.IN_PROGRESS : current;
            case UPDATED -> current;
        };
    }

    private String describe(PullRequestAction action) {
        return switch (action) {
            case OPENED -> "opened";
            case REOPENED -> "reopened";
            case READY_FOR_REVIEW -> "is ready for review";
            case UPDATED -> "updated";
            case MERGED -> "merged";
            case CLOSED -> "closed without merge";
        };
    }

    @Transactional(readOnly = true)
    public List<PullRequestLinkResponse> listForTask(Long taskId, UserPrincipal principal) {
        taskService.requireVisibleTask(taskId, principal);
        return linkRepository.findAllByTaskIdOrderByLastEventAtDesc(taskId).stream()
                .map(l -> new PullRequestLinkResponse(l.getProvider(), l.getRepo(), l.getNumber(), l.getUrl(),
                        l.getTitle(), l.getState(), l.getLastEventAt()))
                .toList();
    }
}
