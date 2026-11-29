package com.leavemanagement.controller;

import com.leavemanagement.dto.ApiResponse;
import com.leavemanagement.entity.Employee;
import com.leavemanagement.security.CurrentUser;
import com.leavemanagement.service.AuditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Audit Log", description = "Security-relevant activity history")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping("/api/admin/audit-logs")
    @Operation(summary = "Audit history for the current company")
    public ResponseEntity<?> getCompanyLogs(@CurrentUser Employee employee,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "25") int size) {
        if (employee == null || employee.getCompany() == null) {
            throw new AccessDeniedException("Company admin account required");
        }
        return ResponseEntity.ok(new ApiResponse(true, "Success",
            auditService.getCompanyLogs(employee.getCompany().getId(), page, size)));
    }

    @GetMapping("/api/platform/audit-logs")
    @Operation(summary = "Audit history across the platform")
    public ResponseEntity<?> getPlatformLogs(@RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "25") int size,
                                             @RequestParam(required = false) Long companyId) {
        return ResponseEntity.ok(new ApiResponse(true, "Success",
            auditService.getAllLogs(companyId, page, size)));
    }
}
