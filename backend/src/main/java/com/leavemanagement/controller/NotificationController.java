package com.leavemanagement.controller;

import com.leavemanagement.dto.ApiResponse;
import com.leavemanagement.entity.Employee;
import com.leavemanagement.security.CurrentUser;
import com.leavemanagement.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Notifications", description = "In-app notifications for the current user")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @Operation(summary = "List notifications for current user")
    public ResponseEntity<?> getNotifications(@CurrentUser Employee employee,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(new ApiResponse(true, "Success",
            notificationService.getNotifications(employee, page, size)));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Get unread notification count")
    public ResponseEntity<?> getUnreadCount(@CurrentUser Employee employee) {
        return ResponseEntity.ok(new ApiResponse(true, "Success",
            Map.of("count", notificationService.getUnreadCount(employee))));
    }

    @PutMapping("/{id}/read")
    @Operation(summary = "Mark a notification as read")
    public ResponseEntity<?> markRead(@PathVariable Long id, @CurrentUser Employee employee) {
        try {
            return ResponseEntity.ok(new ApiResponse(true, "Notification marked as read",
                notificationService.markRead(id, employee)));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(404).body(new ApiResponse(false, e.getMessage(), null));
        }
    }

    @PutMapping("/read-all")
    @Operation(summary = "Mark all notifications as read")
    public ResponseEntity<?> markAllRead(@CurrentUser Employee employee) {
        int updated = notificationService.markAllRead(employee);
        return ResponseEntity.ok(new ApiResponse(true, "Notifications marked as read",
            Map.of("updated", updated)));
    }
}
