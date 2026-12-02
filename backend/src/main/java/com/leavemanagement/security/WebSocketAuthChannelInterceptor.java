package com.leavemanagement.security;

import com.leavemanagement.entity.Employee;
import com.leavemanagement.enums.Role;
import com.leavemanagement.repository.EmployeeRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Authenticates WebSocket STOMP connections.
 *
 * <p>How this fits:
 * <ul>
 *   <li>HTTP handshake may pass through normal security, but STOMP has its own frames over the WebSocket.
 *       We authenticate on the STOMP CONNECT frame.</li>
 *   <li>The client sends JWT in STOMP connect header "Authorization: Bearer ..." (or we read it from handshake attributes).</li>
 *   <li>On success, we set a Principal on the STOMP session. Spring then routes /user/queue/... to that Principal.</li>
 *   <li>We also block SUBSCRIBE/SEND to destinations the user should not access.</li>
 * </ul>
 */
@Component
public class WebSocketAuthChannelInterceptor implements ChannelInterceptor {

    private static final Logger log = LoggerFactory.getLogger(WebSocketAuthChannelInterceptor.class);

    private final JwtService jwtService;
    private final EmployeeRepository employeeRepository;

    public WebSocketAuthChannelInterceptor(JwtService jwtService, EmployeeRepository employeeRepository) {
        this.jwtService = jwtService;
        this.employeeRepository = employeeRepository;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) return message;

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            authenticateConnect(accessor);
        } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            authorizeSubscribe(accessor);
        } else if (StompCommand.SEND.equals(accessor.getCommand())) {
            authorizeSend(accessor);
        }

        return message;
    }

    private void authenticateConnect(StompHeaderAccessor accessor) {
        String token = resolveToken(accessor);
        if (token == null) {
            throw new IllegalArgumentException("Missing WebSocket auth token");
        }
        try {
            Claims claims = jwtService.parseToken(token);
            String email = claims.getSubject();
            Employee employee = employeeRepository.findByEmail(email).orElse(null);
            if (employee == null || !isAccountUsable(employee) || !tokenVersionMatches(claims, employee)) {
                throw new IllegalArgumentException("Invalid WebSocket session");
            }

            // Principal name is email. convertAndSendToUser(email, ...) uses this name.
            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                email,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + employee.getRole().name()))
            );
            accessor.setUser(auth);
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("WebSocket CONNECT rejected: {}", e.getMessage());
            throw new IllegalArgumentException("WebSocket authentication failed");
        }
    }

    private void authorizeSubscribe(StompHeaderAccessor accessor) {
        if (accessor.getUser() == null) throw new IllegalArgumentException("Unauthenticated WebSocket");
        String destination = accessor.getDestination();
        if (destination == null) return;
        // Allow user-specific queues and public topics we explicitly expose.
        // For now only /user/queue/notifications is used. Future chat topics should be validated here.
        if (destination.startsWith("/user/queue/")) return;
        if (destination.startsWith("/topic/")) {
            throw new IllegalArgumentException("Topic subscription not allowed");
        }
        throw new IllegalArgumentException("Subscription not allowed");
    }

    private void authorizeSend(StompHeaderAccessor accessor) {
        if (accessor.getUser() == null) throw new IllegalArgumentException("Unauthenticated WebSocket");
        String destination = accessor.getDestination();
        // For now we don't accept client SEND frames (notifications are server-pushed only).
        // When chat is built, allow specific /app/chat.* destinations here after validation.
        if (destination != null && destination.startsWith("/app/chat.")) {
            return; // future chat hook
        }
        throw new IllegalArgumentException("Send not allowed");
    }

    private String resolveToken(StompHeaderAccessor accessor) {
        // Preferred: client sends Authorization header in STOMP CONNECT frame.
        List<String> authHeaders = accessor.getNativeHeader("Authorization");
        if (authHeaders != null) {
            for (String h : authHeaders) {
                if (h != null && h.startsWith("Bearer ")) return h.substring(7);
            }
        }
        // Fallback: token passed as query/header during handshake can be stored in session attributes by a handshake interceptor.
        Object token = accessor.getSessionAttributes() != null ? accessor.getSessionAttributes().get("ws_token") : null;
        return token instanceof String s && !s.isBlank() ? s : null;
    }

    private boolean tokenVersionMatches(Claims claims, Employee employee) {
        Integer tokenVersion = claims.get("ver", Integer.class);
        int issuedVersion = tokenVersion == null ? 0 : tokenVersion;
        return issuedVersion == employee.tokenVersionValue();
    }

    private boolean isAccountUsable(Employee employee) {
        if (employee.isDeleted()) return false;
        if (employee.getRole() == Role.SUPER_ADMIN) return true;
        return employee.getCompany() != null && employee.getCompany().isActive();
    }
}
