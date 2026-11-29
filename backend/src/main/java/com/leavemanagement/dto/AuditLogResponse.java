package com.leavemanagement.dto;

import com.leavemanagement.entity.AuditLog;
import lombok.*;

import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuditLogResponse {
    private Long id;
    private Long companyId;
    private Long actorId;
    private String actorName;
    private String actorEmail;
    private String action;
    private String targetType;
    private String targetId;
    private String details;
    private String ipAddress;
    private String userAgent;
    private LocalDateTime createdAt;

    public static AuditLogResponse from(AuditLog log) {
        return AuditLogResponse.builder()
            .id(log.getId())
            .companyId(log.getCompanyId())
            .actorId(log.getActorId())
            .actorName(log.getActorName())
            .actorEmail(log.getActorEmail())
            .action(log.getAction())
            .targetType(log.getTargetType())
            .targetId(log.getTargetId())
            .details(log.getDetails())
            .ipAddress(log.getIpAddress())
            .userAgent(log.getUserAgent())
            .createdAt(log.getCreatedAt())
            .build();
    }
}
