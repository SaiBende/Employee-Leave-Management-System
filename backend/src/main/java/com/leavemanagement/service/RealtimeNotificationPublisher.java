package com.leavemanagement.service;

import com.leavemanagement.dto.NotificationResponse;
import com.leavemanagement.entity.Employee;
import com.leavemanagement.repository.EmployeeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Publishes real-time notification events over WebSocket/STOMP.
 *
 * <p>Spring's SimpMessagingTemplate converts Java objects to JSON and sends them to broker destinations.
 * convertAndSendToUser(userName, destination, payload) sends to "/user/{userName}{destination}".
 * We configured user destination prefix as /user and broker queue as /queue, so
 * convertAndSendToUser(email, "/queue/notifications", payload) delivers to clients subscribed to
 * /user/queue/notifications.
 */
@Service
public class RealtimeNotificationPublisher {

    private static final Logger log = LoggerFactory.getLogger(RealtimeNotificationPublisher.class);

    private final SimpMessagingTemplate messagingTemplate;
    private final EmployeeRepository employeeRepository;

    public RealtimeNotificationPublisher(SimpMessagingTemplate messagingTemplate,
                                         EmployeeRepository employeeRepository) {
        this.messagingTemplate = messagingTemplate;
        this.employeeRepository = employeeRepository;
    }

    public void publishToRecipient(Long recipientId, NotificationResponse notification, long unreadCount) {
        employeeRepository.findById(recipientId)
            .filter(employee -> !employee.isDeleted())
            .ifPresent(employee -> publishToEmail(employee, notification, unreadCount));
    }

    public void publishToEmail(Employee employee, NotificationResponse notification, long unreadCount) {
        if (employee == null || employee.isDeleted() || employee.getEmail() == null) return;
        try {
            Map<String, Object> payload = Map.of(
                "type", "NOTIFICATION_CREATED",
                "notification", notification,
                "unreadCount", unreadCount
            );
            messagingTemplate.convertAndSendToUser(employee.getEmail(), "/queue/notifications", payload);
        } catch (Exception e) {
            log.warn("Failed to publish realtime notification to {}", employee.getEmail(), e);
        }
    }

    public void publishUnreadCount(Long recipientId, long unreadCount) {
        employeeRepository.findById(recipientId)
            .filter(employee -> !employee.isDeleted())
            .ifPresent(employee -> {
                try {
                    messagingTemplate.convertAndSendToUser(employee.getEmail(), "/queue/notifications",
                        Map.of("type", "UNREAD_COUNT", "unreadCount", unreadCount));
                } catch (Exception e) {
                    log.warn("Failed to publish unread count to {}", employee.getEmail(), e);
                }
            });
    }
}
