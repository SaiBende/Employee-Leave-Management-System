package com.leavemanagement.service;

import com.leavemanagement.dto.AuditLogResponse;
import com.leavemanagement.dto.PageResponse;
import com.leavemanagement.entity.AuditLog;
import com.leavemanagement.entity.Employee;
import com.leavemanagement.repository.AuditLogRepository;
import com.leavemanagement.security.ClientIp;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void record(Employee actor,
                       Long companyId,
                       String action,
                       String targetType,
                       String targetId,
                       String details,
                       HttpServletRequest request) {
        record(
            actor != null ? actor.getId() : null,
            actor != null ? actor.getName() : null,
            actor != null ? actor.getEmail() : null,
            companyId, action, targetType, targetId, details, request
        );
    }

    public void record(Long actorId,
                       String actorName,
                       String actorEmail,
                       Long companyId,
                       String action,
                       String targetType,
                       String targetId,
                       String details,
                       HttpServletRequest request) {
        try {
            AuditLog entry = AuditLog.builder()
                .companyId(companyId)
                .actorId(actorId)
                .actorName(truncate(actorName, 100))
                .actorEmail(truncate(actorEmail, 150))
                .action(action)
                .targetType(targetType)
                .targetId(truncate(targetId, 80))
                .details(truncate(details, 1000))
                .ipAddress(request != null ? truncate(ClientIp.of(request), 45) : null)
                .userAgent(request != null
                    ? truncate(request.getHeader("User-Agent"), 255)
                    : null)
                .build();
            auditLogRepository.save(entry);
        } catch (Exception e) {
            // Auditing must never break the operation being audited.
            log.warn("Could not persist audit event {}", action, e);
        }
    }

    public PageResponse<AuditLogResponse> getCompanyLogs(Long companyId,
                                                         int page,
                                                         int size) {
        Pageable pageable = pageRequest(page, size);
        Page<AuditLog> logs =
            auditLogRepository.findByCompanyIdOrderByCreatedAtDesc(companyId, pageable);
        return PageResponse.from(logs, AuditLogResponse::from);
    }

    public PageResponse<AuditLogResponse> getAllLogs(Long companyId,
                                                     int page,
                                                     int size) {
        Pageable pageable = pageRequest(page, size);
        Page<AuditLog> logs = companyId == null
            ? auditLogRepository.findAllByOrderByCreatedAtDesc(pageable)
            : auditLogRepository.findByCompanyIdOrderByCreatedAtDesc(companyId, pageable);
        return PageResponse.from(logs, AuditLogResponse::from);
    }

    private Pageable pageRequest(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        return PageRequest.of(safePage, safeSize);
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
