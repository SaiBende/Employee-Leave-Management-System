package com.leavemanagement.controller;

import com.leavemanagement.dto.*;
import com.leavemanagement.entity.Employee;
import com.leavemanagement.security.CurrentUser;
import com.leavemanagement.service.AuditAction;
import com.leavemanagement.service.AuditService;
import com.leavemanagement.service.CompanyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/platform")
@Tag(name = "Platform Console", description = "Super admin company management")
public class CompanyController {

    private final CompanyService companyService;
    private final AuditService auditService;

    public CompanyController(CompanyService companyService, AuditService auditService) {
        this.companyService = companyService;
        this.auditService = auditService;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Get platform-wide statistics")
    public ResponseEntity<?> getDashboard() {
        return ResponseEntity.ok(new ApiResponse(true, "Success",
            companyService.getDashboard()));
    }

    @GetMapping("/companies")
    @Operation(summary = "List all companies")
    public ResponseEntity<?> getCompanies() {
        List<CompanyResponse> companies = companyService.getAllCompanies();
        return ResponseEntity.ok(new ApiResponse(true, "Success", companies));
    }

    @GetMapping("/companies/{id}")
    @Operation(summary = "Get a company by ID")
    public ResponseEntity<?> getCompany(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(new ApiResponse(true, "Success",
                companyService.getCompany(id)));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/companies")
    @Operation(summary = "Create a company and its first company admin")
    public ResponseEntity<?> createCompany(@Valid @RequestBody CreateCompanyRequest request,
                                           @CurrentUser Employee actor,
                                           HttpServletRequest httpRequest) {
        try {
            CompanyResponse company = companyService.createCompany(request);
            auditService.record(actor, null, AuditAction.COMPANY_CREATED, "COMPANY",
                company.getId().toString(), "Created company " + company.getName(), httpRequest);
            return ResponseEntity.ok(new ApiResponse(true, "Company created", company));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                .body(new ApiResponse(false, e.getMessage(), null));
        }
    }

    @PutMapping("/companies/{id}/status")
    @Operation(summary = "Activate or suspend a company")
    public ResponseEntity<?> updateStatus(@PathVariable Long id,
                                          @Valid @RequestBody UpdateCompanyStatusRequest request,
                                          @CurrentUser Employee actor,
                                          HttpServletRequest httpRequest) {
        try {
            CompanyResponse company = companyService.updateStatus(id, request.isActive());
            auditService.record(actor, null,
                company.isActive() ? AuditAction.COMPANY_ACTIVATED : AuditAction.COMPANY_SUSPENDED,
                "COMPANY", company.getId().toString(),
                (company.isActive() ? "Activated " : "Suspended ") + company.getName(),
                httpRequest);
            return ResponseEntity.ok(new ApiResponse(true,
                company.isActive() ? "Company activated" : "Company suspended", company));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                .body(new ApiResponse(false, e.getMessage(), null));
        }
    }

    @PostMapping("/companies/{id}/reset-admin-password")
    @Operation(summary = "Issue a temporary password for a company admin")
    public ResponseEntity<?> resetAdminPassword(@PathVariable Long id,
                                                @CurrentUser Employee actor,
                                                HttpServletRequest httpRequest) {
        try {
            ResetPasswordResponse result = companyService.resetCompanyAdminPassword(id);
            auditService.record(actor, null, AuditAction.PASSWORD_RESET, "USER",
                result.getUserId().toString(),
                "Temporary password issued for company admin " + result.getEmail(),
                httpRequest);
            return ResponseEntity.ok(new ApiResponse(true,
                "Temporary password generated", result));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiResponse(false, e.getMessage(), null));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                .body(new ApiResponse(false, e.getMessage(), null));
        }
    }

    @GetMapping("/admins")
    @Operation(summary = "List platform super admins")
    public ResponseEntity<?> getSuperAdmins() {
        return ResponseEntity.ok(new ApiResponse(true, "Success",
            companyService.getSuperAdmins()));
    }

    @PostMapping("/admins")
    @Operation(summary = "Create an additional platform super admin")
    public ResponseEntity<?> createSuperAdmin(@Valid @RequestBody CreateSuperAdminRequest request,
                                              @CurrentUser Employee actor,
                                              HttpServletRequest httpRequest) {
        try {
            SuperAdminResponse created = companyService.createSuperAdmin(request);
            auditService.record(actor, null, AuditAction.SUPER_ADMIN_CREATED, "USER",
                created.getId().toString(),
                "Created super admin " + created.getEmail(), httpRequest);
            return ResponseEntity.ok(new ApiResponse(true,
                "Super admin created", created));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                .body(new ApiResponse(false, e.getMessage(), null));
        }
    }
}
