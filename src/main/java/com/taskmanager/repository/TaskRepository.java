package com.taskmanager.repository;

import com.taskmanager.entity.Task;
import com.taskmanager.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {

    Page<Task> findByAssignee(User assignee, Pageable pageable);

    Page<Task> findByCreator(User creator, Pageable pageable);

    Page<Task> findByTeamId(Long teamId, Pageable pageable);

    Page<Task> findByAssigneeAndStatus(User assignee, Task.Status status, Pageable pageable);

    @Query("SELECT t FROM Task t WHERE " +
           "(LOWER(t.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(t.description) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
           "AND (:assigneeId IS NULL OR t.assignee.id = :assigneeId)")
    Page<Task> searchTasks(@Param("keyword") String keyword,
                           @Param("assigneeId") Long assigneeId,
                           Pageable pageable);

    @Query("SELECT t FROM Task t WHERE t.dueDate <= :date AND t.status NOT IN ('COMPLETED', 'ARCHIVED')")
    List<Task> findTasksDueSoon(@Param("date") LocalDate date);

    @Query("SELECT t FROM Task t WHERE t.team.id = :teamId AND " +
           "(LOWER(t.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(t.description) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<Task> searchTasksByTeam(@Param("teamId") Long teamId,
                                  @Param("keyword") String keyword,
                                  Pageable pageable);
}
