package com.leavemanagement.service;

import com.leavemanagement.dto.NotificationResponse;
import com.leavemanagement.dto.PageResponse;
import com.leavemanagement.entity.Employee;
import com.leavemanagement.entity.Notification;
import com.leavemanagement.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final RealtimeNotificationPublisher realtimePublisher;

    public NotificationService(NotificationRepository notificationRepository,
                               RealtimeNotificationPublisher realtimePublisher) {
        this.notificationRepository = notificationRepository;
        this.realtimePublisher = realtimePublisher;
    }

    public void notifyRecipient(Long companyId,
                                Long recipientId,
                                Employee actor,
                                String type,
                                String title,
                                String message,
                                String targetType,
                                String targetId,
                                String actionUrl) {
        if (companyId == null || recipientId == null) return;
        if (actor != null && Objects.equals(actor.getId(), recipientId)) return;
        try {
            Notification saved = notificationRepository.save(Notification.builder()
                .companyId(companyId)
                .recipientId(recipientId)
                .actorId(actor != null ? actor.getId() : null)
                .actorName(actor != null ? truncate(actor.getName(), 100) : null)
                .type(type)
                .title(truncate(title, 200))
                .message(truncate(message, 1000))
                .targetType(truncate(targetType, 40))
                .targetId(truncate(targetId, 80))
                .actionUrl(truncate(actionUrl, 255))
                .build());
            long unread = notificationRepository.countByRecipientIdAndReadAtIsNull(recipientId);
            realtimePublisher.publishToRecipient(recipientId, NotificationResponse.from(saved), unread);
        } catch (Exception e) {
            log.warn("Could not create notification {} for recipient {}", type, recipientId, e);
        }
    }

    public void notifyRecipients(Long companyId,
                                 List<Employee> recipients,
                                 Employee actor,
                                 String type,
                                 String title,
                                 String message,
                                 String targetType,
                                 String targetId,
                                 String actionUrl) {
        if (recipients == null) return;
        for (Employee recipient : recipients) {
            if (recipient == null) continue;
            notifyRecipient(companyId, recipient.getId(), actor, type, title, message, targetType, targetId, actionUrl);
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> getNotifications(Employee user, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(50, Math.max(1, size));
        var result = notificationRepository.findByRecipientIdOrderByCreatedAtDesc(
            user.getId(), PageRequest.of(safePage, safeSize));
        return PageResponse.from(result, NotificationResponse::from);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Employee user) {
        return notificationRepository.countByRecipientIdAndReadAtIsNull(user.getId());
    }

    @Transactional
    public NotificationResponse markRead(Long notificationId, Employee user) {
        Notification notification = notificationRepository.findByIdAndRecipientId(notificationId, user.getId())
            .orElseThrow(() -> new IllegalArgumentException("Notification not found"));
        if (notification.getReadAt() == null) {
            notification.setReadAt(LocalDateTime.now());
            notification = notificationRepository.save(notification);
            realtimePublisher.publishUnreadCount(user.getId(),
                notificationRepository.countByRecipientIdAndReadAtIsNull(user.getId()));
        }
        return NotificationResponse.from(notification);
    }

    @Transactional
    public int markAllRead(Employee user) {
        int updated = notificationRepository.markAllRead(user.getId(), LocalDateTime.now());
        if (updated > 0) realtimePublisher.publishUnreadCount(user.getId(), 0);
        return updated;
    }

    private String truncate(String value, int maxLength) {
        if (value == null) return null;
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
