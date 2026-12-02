package com.leavemanagement.config;

import com.leavemanagement.security.JwtAuthenticationFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.csrf.CsrfTokenRequestHandler;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.InvalidCsrfTokenException;
import org.springframework.security.web.csrf.MissingCsrfTokenException;
import org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler;
import org.springframework.util.StringUtils;

import java.util.function.Supplier;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtFilter;
    private final boolean csrfCookieSecure;

    public SecurityConfig(JwtAuthenticationFilter jwtFilter,
                          @Value("${app.security.csrf-cookie-secure:false}")
                          boolean csrfCookieSecure) {
        this.jwtFilter = jwtFilter;
        this.csrfCookieSecure = csrfCookieSecure;
    }

    @Bean
    public CsrfTokenRepository csrfTokenRepository() {
        CookieCsrfTokenRepository repository =
            CookieCsrfTokenRepository.withHttpOnlyFalse();
        repository.setCookieName("XSRF-TOKEN");
        repository.setHeaderName("X-XSRF-TOKEN");
        repository.setCookiePath("/");
        repository.setCookieCustomizer(cookie -> cookie
            .sameSite("Lax")
            .secure(csrfCookieSecure));
        return repository;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http,
                                           CsrfTokenRepository csrfTokenRepository) throws Exception {
        CsrfTokenRequestHandler csrfHandler = new SpaCsrfTokenRequestHandler();

        http
            .csrf(csrf -> csrf
                .csrfTokenRepository(csrfTokenRepository)
                .csrfTokenRequestHandler(csrfHandler)
                // Bearer tokens are never attached automatically by a browser,
                // so CSRF does not apply to non-browser API clients. The three
                // anonymous JSON endpoints are also exempt so API clients can
                // obtain a Bearer token with a single request; cross-site form
                // posts cannot produce the application/json body they require.
                .ignoringRequestMatchers(this::isCsrfExempt))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint((request, response, exception) ->
                    writeError(response, HttpServletResponse.SC_UNAUTHORIZED,
                        "Authentication required", "UNAUTHORIZED"))
                .accessDeniedHandler((request, response, exception) -> {
                    if (exception instanceof InvalidCsrfTokenException
                        || exception instanceof MissingCsrfTokenException) {
                        writeError(response, HttpServletResponse.SC_FORBIDDEN,
                            "Invalid or missing CSRF token", "CSRF");
                    } else {
                        writeError(response, HttpServletResponse.SC_FORBIDDEN,
                            "Access denied", "FORBIDDEN");
                    }
                }))
            .headers(headers -> {
                headers.frameOptions(frame -> frame.deny());
                headers.referrerPolicy(referrer -> referrer
                    .policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER));
                headers.permissionsPolicy(permissions -> permissions
                    .policy("camera=(), microphone=(), geolocation=()"));
                headers.httpStrictTransportSecurity(hsts -> hsts
                    .includeSubDomains(true)
                    .maxAgeInSeconds(31536000));
            })
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.POST, "/api/auth/change-password").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/auth/ws-token").authenticated()
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/api/hello", "/api/health").permitAll()
                .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
                // WebSocket/SockJS handshake uses HTTP; STOMP CONNECT is authenticated by WebSocketAuthChannelInterceptor.
                .requestMatchers("/ws/**").permitAll()
                .requestMatchers("/api/platform/**").hasRole("SUPER_ADMIN")
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/manager/**").hasAnyRole("ADMIN", "MANAGER")
                .requestMatchers("/api/dashboard/manager").hasRole("MANAGER")
                .requestMatchers(HttpMethod.GET, "/api/leave-balances/me").hasAnyRole("ADMIN", "MANAGER", "EMPLOYEE")
                .requestMatchers("/api/leave-balances/**").hasAnyRole("ADMIN", "MANAGER")
                .requestMatchers("/api/departments/**").hasAnyRole("ADMIN", "MANAGER", "EMPLOYEE")
                .requestMatchers(HttpMethod.GET, "/api/employees/me").hasAnyRole("SUPER_ADMIN", "ADMIN", "MANAGER", "EMPLOYEE")
                .requestMatchers(HttpMethod.GET, "/api/employees").hasAnyRole("ADMIN", "MANAGER")
                .requestMatchers(HttpMethod.POST, "/api/employees/*/reset-password").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/employees/*/reactivate").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/employees/**").hasAnyRole("ADMIN", "MANAGER", "EMPLOYEE")
                .requestMatchers(HttpMethod.POST, "/api/employees").hasAnyRole("ADMIN", "MANAGER")
                .requestMatchers(HttpMethod.PUT, "/api/employees/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/employees/**").hasRole("ADMIN")
                .requestMatchers("/api/notifications/**").hasAnyRole("SUPER_ADMIN", "ADMIN", "MANAGER", "EMPLOYEE")
                .requestMatchers("/api/leaves/**").hasAnyRole("ADMIN", "MANAGER", "EMPLOYEE")
                .requestMatchers("/api/dashboard/**").hasAnyRole("ADMIN", "MANAGER", "EMPLOYEE")
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    private boolean isCsrfExempt(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            return true;
        }
        String path = request.getRequestURI();
        // SockJS/WebSocket transport uses HTTP requests under /ws/**; STOMP auth is handled separately.
        if (path != null && (path.equals("/ws") || path.startsWith("/ws/"))) {
            return true;
        }
        return "POST".equals(request.getMethod())
            && ("/api/auth/login".equals(path)
                || "/api/auth/setup".equals(path)
                || "/api/auth/signup-company".equals(path));
    }

    static final class SpaCsrfTokenRequestHandler implements CsrfTokenRequestHandler {
        private final CsrfTokenRequestHandler plain = new CsrfTokenRequestAttributeHandler();
        private final CsrfTokenRequestHandler xor = new XorCsrfTokenRequestAttributeHandler();

        @Override
        public void handle(HttpServletRequest request, HttpServletResponse response,
                           Supplier<org.springframework.security.web.csrf.CsrfToken> csrfToken) {
            // Always use XorCsrfTokenRequestAttributeHandler to provide BREACH protection of the CsrfToken
            // when it is rendered in response bodies.
            this.xor.handle(request, response, csrfToken);
            // Force the deferred token to be loaded so the cookie is written.
            csrfToken.get();
        }

        @Override
        public String resolveCsrfTokenValue(HttpServletRequest request,
                                            org.springframework.security.web.csrf.CsrfToken csrfToken) {
            String headerValue = request.getHeader(csrfToken.getHeaderName());
            // If the request contains a header, use the plain handler to allow the raw token.
            // If not, fall back to XOR (e.g. form parameter).
            return (StringUtils.hasText(headerValue) ? this.plain : this.xor)
                .resolveCsrfTokenValue(request, csrfToken);
        }
    }

    private void writeError(HttpServletResponse response,
                            int status,
                            String message,
                            String code) throws java.io.IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(
            "{\"success\":false,\"message\":\"" + message + "\",\"code\":\"" + code + "\"}");
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config)
            throws Exception {
        return config.getAuthenticationManager();
    }
}
