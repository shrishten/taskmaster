package com.taskmanager.dto.request;

import com.taskmanager.entity.Task;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.util.Set;

public class TaskRequest {

    @Data
    public static class Create {
        @NotBlank
        @Size(max = 200)
        private String title;

        private String description;

        private LocalDate dueDate;

        private Task.Priority priority = Task.Priority.MEDIUM;

        private Long assigneeId;

        private Long teamId;

        private Set<String> tags;
    }

    @Data
    public static class Update {
        @Size(max = 200)
        private String title;

        private String description;

        private LocalDate dueDate;

        private Task.Priority priority;

        private Task.Status status;

        private Long assigneeId;

        private Set<String> tags;
    }

    @Data
    public static class Filter {
        private Task.Status status;
        private Task.Priority priority;
        private Long assigneeId;
        private Long teamId;
        private String keyword;
        private LocalDate dueBefore;
        private LocalDate dueAfter;
    }
}
