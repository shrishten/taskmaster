package com.taskmanager.service.impl;

import com.taskmanager.dto.response.ResponseDtos;
import com.taskmanager.entity.Attachment;
import com.taskmanager.entity.Task;
import com.taskmanager.entity.User;
import com.taskmanager.exception.BadRequestException;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.exception.UnauthorizedException;
import com.taskmanager.repository.AttachmentRepository;
import com.taskmanager.repository.TaskRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AttachmentService {

    private final AttachmentRepository attachmentRepository;
    private final TaskRepository taskRepository;
    private final UserService userService;

    @Value("${app.upload.dir}")
    private String uploadDir;

    @PostConstruct
    public void init() throws IOException {
        Files.createDirectories(Paths.get(uploadDir));
    }

    @Transactional
    public ResponseDtos.AttachmentResponse uploadAttachment(Long taskId, MultipartFile file) {
        User currentUser = userService.getCurrentUser();
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task", taskId));

        if (file.isEmpty()) {
            throw new BadRequestException("File cannot be empty");
        }

        String originalFilename = file.getOriginalFilename();
        String uniqueFilename = UUID.randomUUID() + "_" + originalFilename;
        Path filePath = Paths.get(uploadDir, uniqueFilename);

        try {
            Files.copy(file.getInputStream(), filePath);
        } catch (IOException e) {
            throw new RuntimeException("Failed to store file", e);
        }

        Attachment attachment = Attachment.builder()
                .filename(uniqueFilename)
                .originalFilename(originalFilename)
                .fileUrl("/api/attachments/" + uniqueFilename)
                .fileSize(file.getSize())
                .contentType(file.getContentType())
                .task(task)
                .uploader(currentUser)
                .build();

        return toDto(attachmentRepository.save(attachment));
    }

    public List<ResponseDtos.AttachmentResponse> getTaskAttachments(Long taskId) {
        if (!taskRepository.existsById(taskId)) {
            throw new ResourceNotFoundException("Task", taskId);
        }
        return attachmentRepository.findByTaskId(taskId).stream().map(this::toDto).toList();
    }

    @Transactional
    public void deleteAttachment(Long attachmentId) {
        User currentUser = userService.getCurrentUser();
        Attachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Attachment", attachmentId));

        if (!attachment.getUploader().getId().equals(currentUser.getId())) {
            throw new UnauthorizedException("You can only delete your own attachments");
        }

        // Delete file from disk
        try {
            Path filePath = Paths.get(uploadDir, attachment.getFilename());
            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            // Log but don't fail on disk cleanup errors
        }

        attachmentRepository.delete(attachment);
    }

    private ResponseDtos.AttachmentResponse toDto(Attachment a) {
        return ResponseDtos.AttachmentResponse.builder()
                .id(a.getId())
                .filename(a.getFilename())
                .originalFilename(a.getOriginalFilename())
                .fileUrl(a.getFileUrl())
                .fileSize(a.getFileSize())
                .contentType(a.getContentType())
                .uploader(userService.toUserSummary(a.getUploader()))
                .createdAt(a.getCreatedAt())
                .build();
    }
}
