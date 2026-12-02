package com.leavemanagement.service;

import com.leavemanagement.dto.ApiResponse;
import com.leavemanagement.dto.LeaveCommentResponse;
import com.leavemanagement.dto.LeaveRequest;
import com.leavemanagement.dto.LeaveResponse;
import com.leavemanagement.entity.Employee;
import com.leavemanagement.entity.Leave;
import com.leavemanagement.entity.LeaveComment;
import com.leavemanagement.enums.LeaveStatus;
import com.leavemanagement.enums.LeaveType;
import com.leavemanagement.enums.Role;
import com.leavemanagement.repository.EmployeeRepository;
import com.leavemanagement.repository.LeaveBalanceRepository;
import com.leavemanagement.repository.LeaveCommentRepository;
import com.leavemanagement.repository.LeaveRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Stream;

@Service
public class LeaveService {

    private final LeaveRepository leaveRepository;
    private final EmployeeRepository employeeRepository;
    private final LeaveCommentRepository commentRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final NotificationService notificationService;

    public LeaveService(LeaveRepository leaveRepository,
                        EmployeeRepository employeeRepository,
                        LeaveCommentRepository commentRepository,
                        LeaveBalanceRepository leaveBalanceRepository,
                        NotificationService notificationService) {
        this.leaveRepository = leaveRepository;
        this.employeeRepository = employeeRepository;
        this.commentRepository = commentRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
        this.notificationService = notificationService;
    }

    public LeaveResponse apply(LeaveRequest request, Employee employee) {
        requireCompanyId(employee);

        Leave leave = Leave.builder()
            .employee(employee)
            .leaveType(LeaveType.valueOf(request.getLeaveType().toUpperCase()))
            .startDate(request.getStartDate())
            .endDate(request.getEndDate())
            .reason(request.getReason())
            .status(LeaveStatus.PENDING)
            .build();

        leave = leaveRepository.save(leave);
        notifyLeaveApplied(leave, employee);
        return toResponse(leave);
    }

    public List<LeaveResponse> getMyLeaves(Employee employee) {
        return leaveRepository.findByEmployeeIdOrderByCreatedAtDesc(employee.getId())
            .stream().map(this::toResponse).toList();
    }

    public LeaveResponse getLeaveById(Long id, Employee employee) {
        Leave leave = leaveRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Leave not found"));

        if (!sameCompany(employee, leave.getEmployee())) {
            throw new SecurityException("Access denied");
        }

        if (!leave.getEmployee().getId().equals(employee.getId())
            && !isManagerOf(employee, leave.getEmployee())
            && employee.getRole() != Role.ADMIN) {
            throw new SecurityException("Access denied");
        }

        return toResponse(leave);
    }

    public LeaveResponse updateLeave(Long id, LeaveRequest request, Employee employee) {
        Leave leave = leaveRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Leave not found"));

        if (!leave.getEmployee().getId().equals(employee.getId())) {
            throw new SecurityException("Access denied");
        }
        if (leave.getStatus() != LeaveStatus.PENDING) {
            throw new IllegalArgumentException("Can only edit pending leaves");
        }

        leave.setLeaveType(LeaveType.valueOf(request.getLeaveType().toUpperCase()));
        leave.setStartDate(request.getStartDate());
        leave.setEndDate(request.getEndDate());
        leave.setReason(request.getReason());

        leave = leaveRepository.save(leave);
        return toResponse(leave);
    }

    public ApiResponse cancelLeave(Long id, Employee employee) {
        Leave leave = leaveRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Leave not found"));

        if (!leave.getEmployee().getId().equals(employee.getId())) {
            throw new SecurityException("Access denied");
        }
        if (leave.getStatus() == LeaveStatus.CANCELLED) {
            throw new IllegalArgumentException("Leave is already cancelled");
        }
        if (leave.getStatus() != LeaveStatus.PENDING && leave.getStatus() != LeaveStatus.APPROVED) {
            throw new IllegalArgumentException("Only pending or approved leaves can be cancelled");
        }
        if (leave.getEndDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Cannot cancel a leave whose dates have already passed");
        }

        boolean wasApproved = leave.getStatus() == LeaveStatus.APPROVED;
        leave.setStatus(LeaveStatus.CANCELLED);
        leave.setCancelledBy(employee);
        leave.setCancelledAt(LocalDateTime.now());
        leave = leaveRepository.save(leave);

        if (wasApproved) {
            restoreBalance(leave);
            addSystemComment(leave, "CANCELLED - cancelled by " + employee.getName(), employee);
        }
        notifyLeaveCancelled(leave, employee, wasApproved);

        return new ApiResponse(true, "Leave cancelled successfully", toResponse(leave));
    }

    private void restoreBalance(Leave leave) {
        int year = leave.getStartDate().getYear();
        int days = (int) ChronoUnit.DAYS.between(leave.getStartDate(), leave.getEndDate()) + 1;
        leaveBalanceRepository
            .findByEmployeeIdAndLeaveTypeAndYear(leave.getEmployee().getId(), leave.getLeaveType(), year)
            .ifPresent(balance -> {
                balance.setUsedDays(Math.max(0, balance.getUsedDays() - days));
                leaveBalanceRepository.save(balance);
            });
    }

    public List<LeaveResponse> searchLeaves(Employee employee, String type, String status) {
        List<Leave> leaves;

        if (type != null && !type.isBlank()) {
            LeaveType leaveType = LeaveType.valueOf(type.toUpperCase());
            leaves = leaveRepository.findByEmployeeIdAndLeaveTypeOrderByCreatedAtDesc(
                employee.getId(), leaveType);
        } else if (status != null && !status.isBlank()) {
            LeaveStatus leaveStatus = LeaveStatus.valueOf(status.toUpperCase());
            leaves = leaveRepository.findByEmployeeIdAndStatusOrderByCreatedAtDesc(
                employee.getId(), leaveStatus);
        } else {
            leaves = leaveRepository.findByEmployeeIdOrderByCreatedAtDesc(employee.getId());
        }

        return leaves.stream().map(this::toResponse).toList();
    }

    public List<LeaveResponse> getCalendarLeaves(Employee employee) {
        Long companyId = requireCompanyId(employee);
        List<Leave> leaves;

        switch (employee.getRole()) {
            case ADMIN -> leaves = leaveRepository
                .findByEmployeeCompanyIdOrderByCreatedAtDesc(companyId);
            case MANAGER -> {
                List<Long> teamIds = employeeRepository.findByManagerIdAndDeletedAtIsNull(employee.getId())
                    .stream().map(Employee::getId).toList();
                List<Leave> own = leaveRepository.findByEmployeeIdOrderByCreatedAtDesc(employee.getId());
                leaves = teamIds.isEmpty()
                    ? own
                    : Stream.concat(leaveRepository.findByEmployeeIdIn(teamIds).stream(), own.stream())
                        .distinct().toList();
            }
            default -> leaves = leaveRepository.findByEmployeeIdOrderByCreatedAtDesc(employee.getId());
        }

        return leaves.stream().map(this::toResponse).toList();
    }

    public List<LeaveResponse> getEmployeeLeaves(Long employeeId, Employee currentUser) {
        Employee target = employeeRepository.findById(employeeId)
            .orElseThrow(() -> new IllegalArgumentException("Employee not found"));

        if (!sameCompany(currentUser, target)) {
            throw new SecurityException("Access denied");
        }

        if (!currentUser.getId().equals(employeeId)
            && !isManagerOf(currentUser, target)
            && currentUser.getRole() != Role.ADMIN) {
            throw new SecurityException("Access denied");
        }

        return leaveRepository.findByEmployeeIdOrderByCreatedAtDesc(employeeId)
            .stream().map(this::toResponse).toList();
    }

    private boolean isManagerOf(Employee manager, Employee employee) {
        return employee.getManager() != null
            && employee.getManager().getId().equals(manager.getId());
    }

    public LeaveCommentResponse addComment(Long leaveId, String comment, Employee actor) {
        if (comment == null || comment.isBlank()) {
            throw new IllegalArgumentException("Comment cannot be empty");
        }

        Leave leave = leaveRepository.findById(leaveId)
            .orElseThrow(() -> new IllegalArgumentException("Leave not found"));

        if (!canAccess(leave, actor)) {
            throw new SecurityException("Access denied");
        }

        LeaveComment saved = commentRepository.save(LeaveComment.builder()
            .leave(leave)
            .author(actor)
            .comment(comment.trim())
            .build());
        notifyCommentAdded(leave, actor, comment.trim());
        return LeaveCommentResponse.from(saved);
    }

    public void addSystemComment(Leave leave, String comment, Employee author) {
        commentRepository.save(LeaveComment.builder()
            .leave(leave)
            .author(author)
            .comment(comment)
            .build());
    }

    private boolean canAccess(Leave leave, Employee actor) {
        return sameCompany(actor, leave.getEmployee())
            && (actor.getRole() == Role.ADMIN
            || leave.getEmployee().getId().equals(actor.getId())
            || isManagerOf(actor, leave.getEmployee()));
    }

    private boolean sameCompany(Employee actor, Employee employee) {
        return actor.getCompany() != null
            && employee.getCompany() != null
            && actor.getCompany().getId().equals(employee.getCompany().getId());
    }

    private Long requireCompanyId(Employee employee) {
        if (employee.getCompany() == null) {
            throw new SecurityException("Account is not linked to a company");
        }
        return employee.getCompany().getId();
    }

    private List<LeaveCommentResponse> getComments(Long leaveId) {
        return commentRepository.findByLeaveIdOrderByCreatedAtAsc(leaveId)
            .stream().map(LeaveCommentResponse::from).toList();
    }

    private void notifyLeaveApplied(Leave leave, Employee actor) {
        Long companyId = requireCompanyId(actor);
        String title = "New leave request";
        String message = actor.getName() + " requested " + leave.getLeaveType().name().toLowerCase()
            + " leave (" + leave.getStartDate() + " to " + leave.getEndDate() + ")";
        String targetId = String.valueOf(leave.getId());
        if (actor.getRole() == Role.MANAGER || actor.getRole() == Role.ADMIN) {
            List<Employee> admins = employeeRepository.findByCompanyIdAndRoleAndDeletedAtIsNull(companyId, Role.ADMIN)
                .stream().filter(e -> !e.getId().equals(actor.getId())).toList();
            notificationService.notifyRecipients(companyId, admins, actor, "LEAVE_APPLIED", title, message, "LEAVE", targetId, "/admin/pending");
        } else if (actor.getManager() != null) {
            notificationService.notifyRecipient(companyId, actor.getManager().getId(), actor,
                "LEAVE_APPLIED", title, message, "LEAVE", targetId, "/manager/pending");
        } else {
            List<Employee> admins = employeeRepository.findByCompanyIdAndRoleAndDeletedAtIsNull(companyId, Role.ADMIN);
            notificationService.notifyRecipients(companyId, admins, actor, "LEAVE_APPLIED", title, message, "LEAVE", targetId, "/admin/pending");
        }
    }

    private void notifyLeaveCancelled(Leave leave, Employee actor, boolean wasApproved) {
        Long companyId = requireCompanyId(actor);
        String title = wasApproved ? "Approved leave cancelled" : "Leave request cancelled";
        String message = actor.getName() + " cancelled " + leave.getLeaveType().name().toLowerCase()
            + " leave (" + leave.getStartDate() + " to " + leave.getEndDate() + ")";
        String targetId = String.valueOf(leave.getId());
        List<Employee> admins = employeeRepository.findByCompanyIdAndRoleAndDeletedAtIsNull(companyId, Role.ADMIN)
            .stream().filter(e -> !e.getId().equals(actor.getId())).toList();
        notificationService.notifyRecipients(companyId, admins, actor,
            wasApproved ? "LEAVE_CANCELLED_APPROVED" : "LEAVE_CANCELLED",
            title, message, "LEAVE", targetId, "/admin/leaves");
        if (actor.getManager() != null && !actor.getManager().getId().equals(actor.getId())) {
            notificationService.notifyRecipient(companyId, actor.getManager().getId(), actor,
                wasApproved ? "LEAVE_CANCELLED_APPROVED" : "LEAVE_CANCELLED",
                title, message, "LEAVE", targetId, "/manager/pending");
        }
    }

    private void notifyCommentAdded(Leave leave, Employee actor, String comment) {
        Long companyId = requireCompanyId(actor);
        String title = "New comment on leave request";
        String message = actor.getName() + " commented: " + comment;
        String targetId = String.valueOf(leave.getId());

        Employee owner = leave.getEmployee();
        if (!owner.getId().equals(actor.getId())) {
            notificationService.notifyRecipient(companyId, owner.getId(), actor,
                "LEAVE_COMMENT", title, message, "LEAVE", targetId, "/employee/leaves/" + targetId);
        }

        if (owner.getManager() != null && !owner.getManager().getId().equals(actor.getId())) {
            notificationService.notifyRecipient(companyId, owner.getManager().getId(), actor,
                "LEAVE_COMMENT", title, message, "LEAVE", targetId, "/manager/pending");
        }

        if (actor.getRole() != Role.ADMIN) {
            List<Employee> admins = employeeRepository.findByCompanyIdAndRoleAndDeletedAtIsNull(companyId, Role.ADMIN)
                .stream()
                .filter(a -> !a.getId().equals(actor.getId()))
                .filter(a -> !a.getId().equals(owner.getId()))
                .filter(a -> owner.getManager() == null || !a.getId().equals(owner.getManager().getId()))
                .toList();
            notificationService.notifyRecipients(companyId, admins, actor,
                "LEAVE_COMMENT", title, message, "LEAVE", targetId, "/admin/leaves");
        }
    }

    private LeaveResponse toResponse(Leave leave) {
        return LeaveResponse.builder()
            .id(leave.getId())
            .employeeId(leave.getEmployee().getId())
            .employeeName(leave.getEmployee().getName())
            .employeeRole(leave.getEmployee().getRole().name())
            .leaveType(leave.getLeaveType().name())
            .startDate(leave.getStartDate())
            .endDate(leave.getEndDate())
            .reason(leave.getReason())
            .status(leave.getStatus().name())
            .managerComments(leave.getManagerComments())
            .decidedById(leave.getDecidedBy() != null ? leave.getDecidedBy().getId() : null)
            .decidedByName(leave.getDecidedBy() != null ? leave.getDecidedBy().getName() : null)
            .decidedAt(leave.getDecidedAt())
            .cancelledById(leave.getCancelledBy() != null ? leave.getCancelledBy().getId() : null)
            .cancelledByName(leave.getCancelledBy() != null ? leave.getCancelledBy().getName() : null)
            .cancelledAt(leave.getCancelledAt())
            .createdAt(leave.getCreatedAt())
            .updatedAt(leave.getUpdatedAt())
            .comments(getComments(leave.getId()))
            .build();
    }
}