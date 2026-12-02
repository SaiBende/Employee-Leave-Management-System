package com.leavemanagement.config;

import com.leavemanagement.security.WebSocketAuthChannelInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * WebSocket + STOMP configuration.
 *
 * <p>Concepts:
 * <ul>
 *   <li><b>WebSocket</b>: a persistent, full-duplex connection (client &lt;-&gt; server) over ws:// or wss://.
 *       Unlike HTTP request/response, both sides can send messages anytime.</li>
 *   <li><b>STOMP</b>: Simple Text Oriented Messaging Protocol - a lightweight messaging protocol on top of
 *       WebSocket. It gives us destinations, subscriptions, and message semantics (like a mini message broker).</li>
 *   <li><b>SockJS</b>: a browser fallback. If native WebSocket is blocked (old proxy/firewall), SockJS emulates it
 *       using HTTP streaming/long-polling. The client uses the same API.</li>
 *   <li><b>Message broker</b>: routes messages to subscribed clients. We use Spring's simple in-memory broker.
 *       For multi-instance production, swap to an external broker (RabbitMQ/Redis) later.</li>
 * </ul>
 */
@Configuration
@EnableWebSocketMessageBroker // Enables WebSocket message handling, backed by a message broker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final WebSocketAuthChannelInterceptor authChannelInterceptor;

    public WebSocketConfig(WebSocketAuthChannelInterceptor authChannelInterceptor) {
        this.authChannelInterceptor = authChannelInterceptor;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // Client connects to this endpoint. withSockJS() enables fallback transports.
        // setAllowedOriginPatterns is required when credentials/cookies are used.
        registry.addEndpoint("/ws")
            .setAllowedOriginPatterns("http://localhost:*", "http://127.0.0.1:*", "https://*.saibende.in", "https://saibende.in")
            .withSockJS();

        // Also expose a plain WebSocket endpoint (useful for non-browser/native clients).
        registry.addEndpoint("/ws")
            .setAllowedOriginPatterns("http://localhost:*", "http://127.0.0.1:*", "https://*.saibende.in", "https://saibende.in");
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // /topic is for broadcast messages (one-to-many), /queue is for user-specific messages (one-to-one).
        registry.enableSimpleBroker("/topic", "/queue");

        // Messages sent by clients to destinations starting with /app are routed to @MessageMapping methods.
        // Useful for future chat: client sends to /app/chat.send, server handles it.
        registry.setApplicationDestinationPrefixes("/app");

        // Enables /user/queue/... destinations. Spring resolves "/user" to the authenticated Principal.
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        // Intercept inbound STOMP frames (CONNECT, SUBSCRIBE, SEND...) to authenticate/authorize.
        registration.interceptors(authChannelInterceptor);
    }
}
