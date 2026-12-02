package com.leavemanagement.dto;

import com.leavemanagement.entity.Notification;
import lombok.*;

import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class NotificationResponse {
    private Long id;
    private String type;
    private String title;
    private String message;
    private String targetType;
    private String targetId;
    private String actionUrl;
    private Long actorId;
    private String actorName;
    private boolean read;
    private LocalDateTime readAt;
    private LocalDateTime createdAt;

    public static NotificationResponse from(Notification n) {
        return NotificationResponse.builder()
            .id(n.getId())
            .type(n.getType())
            .title(n.getTitle())
            .message(n.getMessage())
            .targetType(n.getTargetType())
            .targetId(n.getTargetId())
            .actionUrl(n.getActionUrl())
            .actorId(n.getActorId())
            .actorName(n.getActorName())
            .read(n.getReadAt() != null)
            .readAt(n.getReadAt())
            .createdAt(n.getCreatedAt())
            .build();
    }
}
