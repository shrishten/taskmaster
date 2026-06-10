package com.taskmanager.controller;

import com.taskmanager.dto.response.ApiResponse;
import com.taskmanager.dto.response.ResponseDtos;
import com.taskmanager.service.impl.AttachmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Attachments", description = "Task attachment endpoints")
@SecurityRequirement(name = "bearerAuth")
public class AttachmentController {

    private final AttachmentService attachmentService;

    @PostMapping("/tasks/{taskId}/attachments")
    @Operation(summary = "Upload attachment to a task")
    public ResponseEntity<ApiResponse<ResponseDtos.AttachmentResponse>> upload(
            @PathVariable Long taskId,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(attachmentService.uploadAttachment(taskId, file)));
    }

    @GetMapping("/tasks/{taskId}/attachments")
    @Operation(summary = "Get attachments for a task")
    public ResponseEntity<ApiResponse<List<ResponseDtos.AttachmentResponse>>> getAttachments(
            @PathVariable Long taskId) {
        return ResponseEntity.ok(ApiResponse.success(attachmentService.getTaskAttachments(taskId)));
    }

    @DeleteMapping("/attachments/{attachmentId}")
    @Operation(summary = "Delete an attachment")
    public ResponseEntity<ApiResponse<Void>> deleteAttachment(@PathVariable Long attachmentId) {
        attachmentService.deleteAttachment(attachmentId);
        return ResponseEntity.ok(ApiResponse.success("Attachment deleted", null));
    }
}
