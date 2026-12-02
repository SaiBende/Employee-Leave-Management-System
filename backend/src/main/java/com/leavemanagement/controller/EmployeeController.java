package com.leavemanagement.controller;

import com.leavemanagement.dto.*;
import com.leavemanagement.entity.Employee;
import com.leavemanagement.enums.Role;
import com.leavemanagement.security.CurrentUser;
import com.leavemanagement.service.AuditAction;
import com.leavemanagement.service.AuditService;
import com.leavemanagement.service.EmployeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/employees")
@Tag(name = "Employees", description = "Employee management endpoints")
public class EmployeeController {

    private final EmployeeService employeeService;
    private final AuditService auditService;

    public EmployeeController(EmployeeService employeeService, AuditService auditService) {
        this.employeeService = employeeService;
        this.auditService = auditService;
    }

    @GetMapping("/me")
    @Operation(summary = "Get current user profile")
    public ResponseEntity<?> getMyProfile(@CurrentUser Employee employee) {
        return ResponseEntity.ok(new ApiResponse(true, "Success",
            employeeService.getMyProfile(employee)));
    }

    @GetMapping
    @Operation(summary = "Get all employees (Admin) or team members (Manager)")
    public ResponseEntity<?> getAllEmployees(@CurrentUser Employee employee) {
        List<EmployeeResponse> employees;
        if (employee.getRole() == Role.ADMIN) {
            employees = employeeService.getAllEmployees(employee.getCompany().getId());
        } else if (employee.getRole() == Role.MANAGER) {
            employees = employeeService.getTeamMembers(employee.getId());
        } else {
            throw new AccessDeniedException("Access denied");
        }
        return ResponseEntity.ok(new ApiResponse(true, "Success", employees));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get employee by ID")
    public ResponseEntity<?> getEmployeeById(@PathVariable Long id,
                                              @CurrentUser Employee employee) {
        try {
            EmployeeResponse emp = employeeService.getEmployeeById(id, employee);
            return ResponseEntity.ok(new ApiResponse(true, "Success", emp));
        } catch (Exception e) {
            return ResponseEntity.status(403)
                .body(new ApiResponse(false, e.getMessage(), null));
        }
    }

    @PostMapping
    @Operation(summary = "Create a new employee (Manager/Admin only)")
    public ResponseEntity<?> createEmployee(@Valid @RequestBody RegisterRequest request,
                                             @CurrentUser Employee employee,
                                             HttpServletRequest httpRequest) {
        if (employee.getRole() != Role.MANAGER && employee.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Only managers and admins can create employees");
        }
        try {
            EmployeeResponse created = employeeService.createEmployee(request, employee);
            auditService.record(employee, companyId(employee), AuditAction.EMPLOYEE_CREATED,
                "USER", created.getId().toString(),
                "Created " + created.getRole() + " " + created.getEmail(), httpRequest);
            return ResponseEntity.ok(new ApiResponse(true, "Employee created", created));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                .body(new ApiResponse(false, e.getMessage(), null));
        }
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update employee (Admin only)")
    public ResponseEntity<?> updateEmployee(@PathVariable Long id,
                                             @RequestBody RegisterRequest request,
                                             @CurrentUser Employee employee,
                                             HttpServletRequest httpRequest) {
        if (employee.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Only admins can update employees");
        }
        try {
            EmployeeResponse updated = employeeService.updateEmployee(id, request, employee);
            auditService.record(employee, companyId(employee), AuditAction.EMPLOYEE_UPDATED,
                "USER", updated.getId().toString(),
                "Updated employee " + updated.getEmail(), httpRequest);
            return ResponseEntity.ok(new ApiResponse(true, "Employee updated", updated));
        } catch (SecurityException e) {
            return ResponseEntity.status(403)
                .body(new ApiResponse(false, e.getMessage(), null));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(new ApiResponse(false, e.getMessage(), null));
        }
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Deactivate employee (Admin only)")
    public ResponseEntity<?> deleteEmployee(@PathVariable Long id,
                                             @CurrentUser Employee employee,
                                             HttpServletRequest httpRequest) {
        if (employee.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Only admins can deactivate employees");
        }
        try {
            EmployeeResponse deleted = employeeService.deleteEmployee(id, employee);
            auditService.record(employee, companyId(employee), AuditAction.EMPLOYEE_DEACTIVATED,
                "USER", deleted.getId().toString(),
                "Deactivated " + deleted.getRole() + " " + deleted.getEmail(), httpRequest);
            return ResponseEntity.ok(new ApiResponse(true, "Employee deactivated", deleted));
        } catch (SecurityException e) {
            return ResponseEntity.status(403)
                .body(new ApiResponse(false, e.getMessage(), null));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(new ApiResponse(false, e.getMessage(), null));
        }
    }

    @PostMapping("/{id}/reactivate")
    @Operation(summary = "Reactivate a deactivated employee (Admin only)")
    public ResponseEntity<?> reactivateEmployee(@PathVariable Long id,
                                                 @CurrentUser Employee employee,
                                                 HttpServletRequest httpRequest) {
        if (employee.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Only admins can reactivate employees");
        }
        try {
            EmployeeResponse restored = employeeService.reactivateEmployee(id, employee);
            auditService.record(employee, companyId(employee), AuditAction.EMPLOYEE_REACTIVATED,
                "USER", restored.getId().toString(),
                "Reactivated " + restored.getRole() + " " + restored.getEmail(), httpRequest);
            return ResponseEntity.ok(new ApiResponse(true, "Employee reactivated", restored));
        } catch (SecurityException e) {
            return ResponseEntity.status(403)
                .body(new ApiResponse(false, e.getMessage(), null));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(new ApiResponse(false, e.getMessage(), null));
        }
    }

    @PostMapping("/{id}/reset-password")
    @Operation(summary = "Issue a temporary password for an employee (Admin only)")
    public ResponseEntity<?> resetPassword(@PathVariable Long id,
                                           @CurrentUser Employee employee,
                                           HttpServletRequest httpRequest) {
        if (employee.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Only admins can reset employee passwords");
        }
        try {
            ResetPasswordResponse result =
                employeeService.resetEmployeePassword(id, employee);
            auditService.record(employee, companyId(employee), AuditAction.PASSWORD_RESET,
                "USER", result.getUserId().toString(),
                "Temporary password issued for " + result.getEmail(), httpRequest);
            return ResponseEntity.ok(new ApiResponse(true,
                "Temporary password generated", result));
        } catch (SecurityException e) {
            return ResponseEntity.status(403)
                .body(new ApiResponse(false, e.getMessage(), null));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                .body(new ApiResponse(false, e.getMessage(), null));
        }
    }

    private Long companyId(Employee employee) {
        return employee.getCompany() != null ? employee.getCompany().getId() : null;
    }
}
