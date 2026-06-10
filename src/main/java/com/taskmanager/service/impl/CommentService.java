package com.taskmanager.service.impl;

import com.taskmanager.dto.request.CommentRequest;
import com.taskmanager.dto.response.ResponseDtos;
import com.taskmanager.entity.Comment;
import com.taskmanager.entity.Notification;
import com.taskmanager.entity.Task;
import com.taskmanager.entity.User;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.exception.UnauthorizedException;
import com.taskmanager.repository.CommentRepository;
import com.taskmanager.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository commentRepository;
    private final TaskRepository taskRepository;
    private final UserService userService;
    private final NotificationService notificationService;

    @Transactional
    public ResponseDtos.CommentResponse addComment(Long taskId, CommentRequest request) {
        User currentUser = userService.getCurrentUser();
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task", taskId));

        Comment comment = Comment.builder()
                .content(request.getContent())
                .task(task)
                .author(currentUser)
                .build();

        Comment saved = commentRepository.save(comment);

        // Notify task creator and assignee (if different from commenter)
        if (!task.getCreator().getId().equals(currentUser.getId())) {
            notificationService.createAndSend(
                    task.getCreator(),
                    currentUser.getUsername() + " commented on task: " + task.getTitle(),
                    Notification.Type.TASK_COMMENTED,
                    task.getId(), "TASK"
            );
        }
        if (task.getAssignee() != null
                && !task.getAssignee().getId().equals(currentUser.getId())
                && !task.getAssignee().getId().equals(task.getCreator().getId())) {
            notificationService.createAndSend(
                    task.getAssignee(),
                    currentUser.getUsername() + " commented on task: " + task.getTitle(),
                    Notification.Type.TASK_COMMENTED,
                    task.getId(), "TASK"
            );
        }

        return toDto(saved);
    }

    public ResponseDtos.PageResponse<ResponseDtos.CommentResponse> getComments(
            Long taskId, Pageable pageable) {
        if (!taskRepository.existsById(taskId)) {
            throw new ResourceNotFoundException("Task", taskId);
        }
        Page<Comment> page = commentRepository.findByTaskId(taskId, pageable);
        return ResponseDtos.PageResponse.<ResponseDtos.CommentResponse>builder()
                .content(page.getContent().stream().map(this::toDto).toList())
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .build();
    }

    @Transactional
    public ResponseDtos.CommentResponse updateComment(Long commentId, CommentRequest request) {
        User currentUser = userService.getCurrentUser();
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment", commentId));

        if (!comment.getAuthor().getId().equals(currentUser.getId())) {
            throw new UnauthorizedException("You can only edit your own comments");
        }

        comment.setContent(request.getContent());
        return toDto(commentRepository.save(comment));
    }

    @Transactional
    public void deleteComment(Long commentId) {
        User currentUser = userService.getCurrentUser();
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment", commentId));

        if (!comment.getAuthor().getId().equals(currentUser.getId())) {
            throw new UnauthorizedException("You can only delete your own comments");
        }
        commentRepository.delete(comment);
    }

    private ResponseDtos.CommentResponse toDto(Comment comment) {
        return ResponseDtos.CommentResponse.builder()
                .id(comment.getId())
                .content(comment.getContent())
                .author(userService.toUserSummary(comment.getAuthor()))
                .taskId(comment.getTask().getId())
                .createdAt(comment.getCreatedAt())
                .updatedAt(comment.getUpdatedAt())
                .build();
    }
}
