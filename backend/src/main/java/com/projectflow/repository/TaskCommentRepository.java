package com.projectflow.repository;

import com.projectflow.domain.TaskComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TaskCommentRepository extends JpaRepository<TaskComment, Long> {

    @Query("SELECT tc FROM TaskComment tc " +
           "LEFT JOIN FETCH tc.author " +
           "WHERE tc.task.id = :taskId " +
           "ORDER BY tc.createdAt ASC")
    List<TaskComment> findAllByTaskIdWithAuthor(@Param("taskId") Long taskId);

    long countByTaskId(Long taskId);
}
