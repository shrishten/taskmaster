package com.taskmanager.service.impl;

import com.taskmanager.dto.response.ResponseDtos;
import com.taskmanager.entity.Notification;
import com.taskmanager.entity.User;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Transactional
    public void createAndSend(User recipient, String message,
                               Notification.Type type, Long referenceId, String referenceType) {
        Notification notification = Notification.builder()
                .recipient(recipient)
                .message(message)
                .type(type)
                .referenceId(referenceId)
                .referenceType(referenceType)
                .build();

        notificationRepository.save(notification);

        // Push via WebSocket
        ResponseDtos.NotificationResponse dto = toDto(notification);
        messagingTemplate.convertAndSendToUser(
                recipient.getEmail(), "/queue/notifications", dto);
    }

    public ResponseDtos.PageResponse<ResponseDtos.NotificationResponse> getMyNotifications(
            User user, Pageable pageable) {
        Page<Notification> page = notificationRepository
                .findByRecipientIdOrderByCreatedAtDesc(user.getId(), pageable);
        return ResponseDtos.PageResponse.<ResponseDtos.NotificationResponse>builder()
                .content(page.getContent().stream().map(this::toDto).toList())
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .build();
    }

    public long getUnreadCount(User user) {
        return notificationRepository.countByRecipientIdAndIsReadFalse(user.getId());
    }

    @Transactional
    public void markAllAsRead(User user) {
        notificationRepository.markAllAsReadByUserId(user.getId());
    }

    @Transactional
    public void markAsRead(Long notificationId, User user) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", notificationId));
        if (!notification.getRecipient().getId().equals(user.getId())) {
            throw new ResourceNotFoundException("Notification", notificationId);
        }
        notification.setIsRead(true);
        notificationRepository.save(notification);
    }

    private ResponseDtos.NotificationResponse toDto(Notification n) {
        return ResponseDtos.NotificationResponse.builder()
                .id(n.getId())
                .message(n.getMessage())
                .type(n.getType().name())
                .isRead(n.getIsRead())
                .referenceId(n.getReferenceId())
                .referenceType(n.getReferenceType())
                .createdAt(n.getCreatedAt())
                .build();
    }
}
