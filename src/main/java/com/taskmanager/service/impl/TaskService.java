package com.taskmanager.service.impl;

import com.taskmanager.dto.request.TaskRequest;
import com.taskmanager.dto.response.ResponseDtos;
import com.taskmanager.entity.*;
import com.taskmanager.exception.BadRequestException;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.exception.UnauthorizedException;
import com.taskmanager.repository.TaskRepository;
import com.taskmanager.repository.TeamRepository;
import com.taskmanager.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final TeamRepository teamRepository;
    private final UserService userService;
    private final NotificationService notificationService;

    @Transactional
    public ResponseDtos.TaskResponse createTask(TaskRequest.Create request) {
        User currentUser = userService.getCurrentUser();

        User assignee = null;
        if (request.getAssigneeId() != null) {
            assignee = userRepository.findById(request.getAssigneeId())
                    .orElseThrow(() -> new ResourceNotFoundException("User", request.getAssigneeId()));
        }

        Team team = null;
        if (request.getTeamId() != null) {
            team = teamRepository.findById(request.getTeamId())
                    .orElseThrow(() -> new ResourceNotFoundException("Team", request.getTeamId()));
            validateTeamMembership(currentUser, team);
        }

        Task task = Task.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .dueDate(request.getDueDate())
                .priority(request.getPriority() != null ? request.getPriority() : Task.Priority.MEDIUM)
                .creator(currentUser)
                .assignee(assignee)
                .team(team)
                .tags(request.getTags() != null ? request.getTags() : new java.util.HashSet<>())
                .build();

        Task saved = taskRepository.save(task);

        // Notify assignee
        if (assignee != null && !assignee.getId().equals(currentUser.getId())) {
            notificationService.createAndSend(
                    assignee,
                    currentUser.getUsername() + " assigned you a task: " + task.getTitle(),
                    Notification.Type.TASK_ASSIGNED,
                    saved.getId(), "TASK"
            );
        }

        return toTaskResponse(saved);
    }

    public ResponseDtos.TaskResponse getTask(Long taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task", taskId));
        return toTaskResponse(task);
    }

    @Transactional
    public ResponseDtos.TaskResponse updateTask(Long taskId, TaskRequest.Update request) {
        User currentUser = userService.getCurrentUser();
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task", taskId));

        if (!task.getCreator().getId().equals(currentUser.getId())
                && (task.getAssignee() == null || !task.getAssignee().getId().equals(currentUser.getId()))) {
            throw new UnauthorizedException("You don't have permission to update this task");
        }

        if (request.getTitle() != null) task.setTitle(request.getTitle());
        if (request.getDescription() != null) task.setDescription(request.getDescription());
        if (request.getDueDate() != null) task.setDueDate(request.getDueDate());
        if (request.getPriority() != null) task.setPriority(request.getPriority());
        if (request.getStatus() != null) task.setStatus(request.getStatus());
        if (request.getTags() != null) task.setTags(request.getTags());

        if (request.getAssigneeId() != null) {
            User newAssignee = userRepository.findById(request.getAssigneeId())
                    .orElseThrow(() -> new ResourceNotFoundException("User", request.getAssigneeId()));
            boolean assigneeChanged = task.getAssignee() == null
                    || !task.getAssignee().getId().equals(request.getAssigneeId());
            task.setAssignee(newAssignee);

            if (assigneeChanged && !newAssignee.getId().equals(currentUser.getId())) {
                notificationService.createAndSend(
                        newAssignee,
                        currentUser.getUsername() + " assigned you a task: " + task.getTitle(),
                        Notification.Type.TASK_ASSIGNED,
                        task.getId(), "TASK"
                );
            }
        }

        return toTaskResponse(taskRepository.save(task));
    }

    @Transactional
    public void deleteTask(Long taskId) {
        User currentUser = userService.getCurrentUser();
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task", taskId));

        if (!task.getCreator().getId().equals(currentUser.getId())) {
            throw new UnauthorizedException("Only the creator can delete this task");
        }
        taskRepository.delete(task);
    }

    public ResponseDtos.PageResponse<ResponseDtos.TaskResponse> getMyTasks(
            Task.Status status, Pageable pageable) {
        User currentUser = userService.getCurrentUser();
        Page<Task> page = status != null
                ? taskRepository.findByAssigneeAndStatus(currentUser, status, pageable)
                : taskRepository.findByAssignee(currentUser, pageable);
        return toPageResponse(page);
    }

    public ResponseDtos.PageResponse<ResponseDtos.TaskResponse> getTeamTasks(
            Long teamId, Pageable pageable) {
        User currentUser = userService.getCurrentUser();
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Team", teamId));
        validateTeamMembership(currentUser, team);
        Page<Task> page = taskRepository.findByTeamId(teamId, pageable);
        return toPageResponse(page);
    }

    public ResponseDtos.PageResponse<ResponseDtos.TaskResponse> searchTasks(
            String keyword, Long assigneeId, Pageable pageable) {
        Page<Task> page = taskRepository.searchTasks(keyword, assigneeId, pageable);
        return toPageResponse(page);
    }

    private void validateTeamMembership(User user, Team team) {
        boolean isMember = team.getOwner().getId().equals(user.getId())
                || team.getMembers().stream().anyMatch(m -> m.getId().equals(user.getId()));
        if (!isMember) {
            throw new UnauthorizedException("You are not a member of this team");
        }
    }

    private ResponseDtos.PageResponse<ResponseDtos.TaskResponse> toPageResponse(Page<Task> page) {
        return ResponseDtos.PageResponse.<ResponseDtos.TaskResponse>builder()
                .content(page.getContent().stream().map(this::toTaskResponse).toList())
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .build();
    }

    public ResponseDtos.TaskResponse toTaskResponse(Task task) {
        return ResponseDtos.TaskResponse.builder()
                .id(task.getId())
                .title(task.getTitle())
                .description(task.getDescription())
                .status(task.getStatus())
                .priority(task.getPriority())
                .dueDate(task.getDueDate())
                .creator(userService.toUserSummary(task.getCreator()))
                .assignee(task.getAssignee() != null ? userService.toUserSummary(task.getAssignee()) : null)
                .team(task.getTeam() != null ? toTeamSummary(task.getTeam()) : null)
                .tags(task.getTags())
                .commentCount(task.getComments().size())
                .attachmentCount(task.getAttachments().size())
                .createdAt(task.getCreatedAt())
                .updatedAt(task.getUpdatedAt())
                .build();
    }

    private ResponseDtos.TeamSummary toTeamSummary(Team team) {
        return ResponseDtos.TeamSummary.builder()
                .id(team.getId())
                .name(team.getName())
                .build();
    }
}
