package com.taskmanager.dto.response;

import com.taskmanager.entity.Task;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

public class ResponseDtos {

    @Data
    @Builder
    public static class AuthResponse {
        private String accessToken;
        private String refreshToken;
        private String tokenType;
        private UserSummary user;
    }

    @Data
    @Builder
    public static class UserSummary {
        private Long id;
        private String username;
        private String email;
        private String fullName;
        private String profilePictureUrl;
        private String bio;
        private String role;
        private LocalDateTime createdAt;
    }

    @Data
    @Builder
    public static class TaskResponse {
        private Long id;
        private String title;
        private String description;
        private Task.Status status;
        private Task.Priority priority;
        private LocalDate dueDate;
        private UserSummary creator;
        private UserSummary assignee;
        private TeamSummary team;
        private Set<String> tags;
        private int commentCount;
        private int attachmentCount;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Data
    @Builder
    public static class TeamSummary {
        private Long id;
        private String name;
        private String description;
        private UserSummary owner;
        private int memberCount;
        private LocalDateTime createdAt;
    }

    @Data
    @Builder
    public static class TeamDetail {
        private Long id;
        private String name;
        private String description;
        private UserSummary owner;
        private List<UserSummary> members;
        private String inviteCode;
        private LocalDateTime createdAt;
    }

    @Data
    @Builder
    public static class CommentResponse {
        private Long id;
        private String content;
        private UserSummary author;
        private Long taskId;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Data
    @Builder
    public static class AttachmentResponse {
        private Long id;
        private String filename;
        private String originalFilename;
        private String fileUrl;
        private Long fileSize;
        private String contentType;
        private UserSummary uploader;
        private LocalDateTime createdAt;
    }

    @Data
    @Builder
    public static class NotificationResponse {
        private Long id;
        private String message;
        private String type;
        private Boolean isRead;
        private Long referenceId;
        private String referenceType;
        private LocalDateTime createdAt;
    }

    @Data
    @Builder
    public static class PageResponse<T> {
        private List<T> content;
        private int page;
        private int size;
        private long totalElements;
        private int totalPages;
        private boolean last;
    }
}
