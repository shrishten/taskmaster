package com.taskmanager.controller;

import com.taskmanager.dto.request.TaskRequest;
import com.taskmanager.dto.response.ApiResponse;
import com.taskmanager.dto.response.ResponseDtos;
import com.taskmanager.entity.Task;
import com.taskmanager.service.impl.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
@Tag(name = "Tasks", description = "Task management endpoints")
@SecurityRequirement(name = "bearerAuth")
public class TaskController {

    private final TaskService taskService;

    @PostMapping
    @Operation(summary = "Create a new task")
    public ResponseEntity<ApiResponse<ResponseDtos.TaskResponse>> createTask(
            @Valid @RequestBody TaskRequest.Create request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Task created", taskService.createTask(request)));
    }

    @GetMapping("/{taskId}")
    @Operation(summary = "Get task by ID")
    public ResponseEntity<ApiResponse<ResponseDtos.TaskResponse>> getTask(@PathVariable Long taskId) {
        return ResponseEntity.ok(ApiResponse.success(taskService.getTask(taskId)));
    }

    @PutMapping("/{taskId}")
    @Operation(summary = "Update a task")
    public ResponseEntity<ApiResponse<ResponseDtos.TaskResponse>> updateTask(
            @PathVariable Long taskId,
            @Valid @RequestBody TaskRequest.Update request) {
        return ResponseEntity.ok(ApiResponse.success(taskService.updateTask(taskId, request)));
    }

    @DeleteMapping("/{taskId}")
    @Operation(summary = "Delete a task")
    public ResponseEntity<ApiResponse<Void>> deleteTask(@PathVariable Long taskId) {
        taskService.deleteTask(taskId);
        return ResponseEntity.ok(ApiResponse.success("Task deleted", null));
    }

    @GetMapping("/my")
    @Operation(summary = "Get tasks assigned to me")
    public ResponseEntity<ApiResponse<ResponseDtos.PageResponse<ResponseDtos.TaskResponse>>> getMyTasks(
            @RequestParam(required = false) Task.Status status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {

        Sort sort = sortDir.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        return ResponseEntity.ok(ApiResponse.success(
                taskService.getMyTasks(status, PageRequest.of(page, size, sort))));
    }

    @GetMapping("/team/{teamId}")
    @Operation(summary = "Get tasks for a team")
    public ResponseEntity<ApiResponse<ResponseDtos.PageResponse<ResponseDtos.TaskResponse>>> getTeamTasks(
            @PathVariable Long teamId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                taskService.getTeamTasks(teamId, PageRequest.of(page, size))));
    }

    @GetMapping("/search")
    @Operation(summary = "Search tasks by keyword")
    public ResponseEntity<ApiResponse<ResponseDtos.PageResponse<ResponseDtos.TaskResponse>>> searchTasks(
            @RequestParam String keyword,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                taskService.searchTasks(keyword, assigneeId, PageRequest.of(page, size))));
    }

    @PatchMapping("/{taskId}/complete")
    @Operation(summary = "Mark task as completed")
    public ResponseEntity<ApiResponse<ResponseDtos.TaskResponse>> completeTask(@PathVariable Long taskId) {
        TaskRequest.Update req = new TaskRequest.Update();
        req.setStatus(Task.Status.COMPLETED);
        return ResponseEntity.ok(ApiResponse.success(taskService.updateTask(taskId, req)));
    }
}
