package com.leavemanagement.controller;

import com.leavemanagement.dto.*;
import com.leavemanagement.entity.Employee;
import com.leavemanagement.enums.Role;
import com.leavemanagement.exception.PortalMismatchException;
import com.leavemanagement.exception.TooManyRequestsException;
import com.leavemanagement.security.AuthCookieService;
import com.leavemanagement.security.ClientIp;
import com.leavemanagement.security.CurrentUser;
import com.leavemanagement.security.JwtService;
import com.leavemanagement.service.AuditAction;
import com.leavemanagement.service.AuditService;
import com.leavemanagement.service.AuthResult;
import com.leavemanagement.service.AuthService;
import com.leavemanagement.service.CompanyService;
import com.leavemanagement.service.RateLimitService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Platform setup, company signup, and role-based login")
public class AuthController {

    private final AuthService authService;
    private final CompanyService companyService;
    private final AuthCookieService authCookieService;
    private final CsrfTokenRepository csrfTokenRepository;
    private final RateLimitService rateLimitService;
    private final AuditService auditService;
    private final JwtService jwtService;

    public AuthController(AuthService authService,
                          CompanyService companyService,
                          AuthCookieService authCookieService,
                          CsrfTokenRepository csrfTokenRepository,
                          RateLimitService rateLimitService,
                          AuditService auditService,
                          JwtService jwtService) {
        this.authService = authService;
        this.companyService = companyService;
        this.authCookieService = authCookieService;
        this.csrfTokenRepository = csrfTokenRepository;
        this.rateLimitService = rateLimitService;
        this.auditService = auditService;
        this.jwtService = jwtService;
    }

    @GetMapping("/csrf")
    @Operation(summary = "Issue a CSRF token for browser clients")
    public ResponseEntity<?> csrf(HttpServletRequest request, HttpServletResponse response) {
        CsrfToken token = csrfTokenRepository.generateToken(request);
        csrfTokenRepository.saveToken(token, request, response);
        return ResponseEntity.ok(new ApiResponse(true, "CSRF token issued",
            Map.of("token", token.getToken())));
    }

    @GetMapping("/me")
    @Operation(summary = "Return the signed-in user, or 401 when there is no session")
    public ResponseEntity<?> me(@CurrentUser Employee employee) {
        if (employee == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new ApiResponse(false, "Authentication required", null));
        }
        return ResponseEntity.ok(new ApiResponse(true, "Success",
            authService.toAuthResponse(employee)));
    }

    @GetMapping("/setup")
    @Operation(summary = "Check whether the platform super admin has been created")
    public ResponseEntity<?> checkSetup() {
        return ResponseEntity.ok(Map.of("needsSetup", authService.needsSetup()));
    }

    @PostMapping("/setup")
    @Operation(summary = "Create the platform super admin (one-time setup)")
    public ResponseEntity<?> setup(@Valid @RequestBody SetupRequest request,
                                   HttpServletRequest httpRequest,
                                   HttpServletResponse httpResponse) {
        String ip = ClientIp.of(httpRequest);
        try {
            rateLimitService.assertSetupAllowed(ip);
            rateLimitService.recordSetup(ip);
            AuthResult result = authService.setup(request);
            authCookieService.setAuthCookie(httpRequest, httpResponse, result.token());
            auditService.record(null, null, result.user().getEmail(),
                null, AuditAction.SETUP_COMPLETED, "PLATFORM", null,
                "Super admin created", httpRequest);
            return ResponseEntity.ok(new ApiResponse(true, "Platform setup complete", result.user()));
        } catch (TooManyRequestsException e) {
            throw e;
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ApiResponse(false, e.getMessage(), null));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                .body(new ApiResponse(false, e.getMessage(), null));
        }
    }

    @PostMapping("/signup-company")
    @Operation(summary = "Create a company and its first company admin")
    public ResponseEntity<?> signupCompany(@Valid @RequestBody CompanySignupRequest request,
                                           HttpServletRequest httpRequest) {
        String ip = ClientIp.of(httpRequest);
        try {
            rateLimitService.assertSignupAllowed(ip);
            rateLimitService.recordSignup(ip);
            CompanySignupResponse response = companyService.signupCompany(request);
            auditService.record(null, null, response.getAdminEmail(),
                response.getCompanyId(), AuditAction.COMPANY_SIGNUP, "COMPANY",
                response.getCompanyId().toString(),
                "Company self-signup: " + response.getCompanyName(), httpRequest);
            return ResponseEntity.ok(new ApiResponse(true, "Company created successfully", response));
        } catch (TooManyRequestsException e) {
            throw e;
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ApiResponse(false, e.getMessage(), null));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                .body(new ApiResponse(false, e.getMessage(), null));
        }
    }

    @GetMapping("/ws-token")
    @Operation(summary = "Issue a token for authenticated WebSocket STOMP CONNECT")
    public ResponseEntity<?> wsToken(@CurrentUser Employee employee) {
        // The browser cannot attach custom headers during the WebSocket/SockJS HTTP handshake in all transports.
        // We issue the existing JWT to authenticated JS, which sends it in STOMP CONNECT header 'Authorization'.
        // WebSocketAuthChannelInterceptor validates it before the session is marked authenticated.
        String token = jwtService.generateToken(
            employee.getEmail(),
            employee.getId(),
            employee.getRole().name(),
            employee.getCompany() != null ? employee.getCompany().getId() : null,
            employee.tokenVersionValue());
        return ResponseEntity.ok(new ApiResponse(true, "Success", java.util.Map.of("token", token)));
    }

    @PostMapping("/change-password")
    @Operation(summary = "Change the signed-in user's password")
    public ResponseEntity<?> changePassword(@Valid @RequestBody ChangePasswordRequest request,
                                            @CurrentUser Employee employee,
                                            HttpServletRequest httpRequest,
                                            HttpServletResponse httpResponse) {
        try {
            rateLimitService.assertPasswordChangeAllowed(employee.getEmail());
            AuthResult result = authService.changePassword(employee, request);
            rateLimitService.clearPasswordChangeFailures(employee.getEmail());
            authCookieService.setAuthCookie(httpRequest, httpResponse, result.token());
            auditService.record(employee, employee.getCompany() != null
                    ? employee.getCompany().getId() : null,
                AuditAction.PASSWORD_CHANGED, "USER", employee.getId().toString(),
                "Password changed", httpRequest);
            return ResponseEntity.ok(new ApiResponse(true, "Password updated successfully", result.user()));
        } catch (TooManyRequestsException e) {
            throw e;
        } catch (BadCredentialsException e) {
            rateLimitService.recordPasswordChangeFailure(employee.getEmail());
            auditService.record(employee, employee.getCompany() != null
                    ? employee.getCompany().getId() : null,
                AuditAction.PASSWORD_CHANGE_FAILED, "USER", employee.getId().toString(),
                "Wrong current password", httpRequest);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new ApiResponse(false, e.getMessage(), null));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                .body(new ApiResponse(false, e.getMessage(), null));
        }
    }

    @PostMapping("/login")
    @Operation(summary = "Login through a role-specific portal")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request,
                                   HttpServletRequest httpRequest,
                                   HttpServletResponse httpResponse) {
        String email = safeEmail(request.getEmail());
        String ip = ClientIp.of(httpRequest);
        try {
            rateLimitService.assertLoginAllowed(ip, email);
            rateLimitService.recordLoginAttempt(ip);
            AuthResult result = authService.login(request);
            rateLimitService.clearLoginFailures(email);
            authCookieService.setAuthCookie(httpRequest, httpResponse, result.token());
            auditService.record(result.user().getId(), result.user().getName(),
                result.user().getEmail(), result.user().getCompanyId(),
                AuditAction.LOGIN_SUCCESS, "USER", result.user().getId().toString(),
                "Portal " + request.getPortal(), httpRequest);
            return ResponseEntity.ok(new ApiResponse(true, "Login successful", result.user()));
        } catch (TooManyRequestsException e) {
            auditService.record(null, null, email, null, AuditAction.LOGIN_BLOCKED,
                "USER", null, "Rate limit reached", httpRequest);
            throw e;
        } catch (PortalMismatchException e) {
            auditService.record(null, null, email, null, AuditAction.LOGIN_PORTAL_MISMATCH,
                "USER", null, "Portal " + request.getPortal(), httpRequest);
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ApiResponse(false, e.getMessage(), Map.of(
                    "role", e.getActualRole().name(),
                    "portal", portalForRole(e.getActualRole())
                )));
        } catch (IllegalStateException e) {
            auditService.record(null, null, email, null, AuditAction.LOGIN_FAILED,
                "USER", null, "Account unavailable", httpRequest);
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ApiResponse(false, e.getMessage(), null));
        } catch (BadCredentialsException e) {
            rateLimitService.recordLoginFailure(email);
            auditService.record(null, null, email, null, AuditAction.LOGIN_FAILED,
                "USER", null, "Invalid credentials", httpRequest);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new ApiResponse(false, "Invalid email or password", null));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                .body(new ApiResponse(false, e.getMessage(), null));
        }
    }

    @PostMapping("/logout")
    @Operation(summary = "End the current browser session")
    public ResponseEntity<?> logout(@CurrentUser Employee employee,
                                    HttpServletRequest httpRequest,
                                    HttpServletResponse httpResponse) {
        authCookieService.clearAuthCookie(httpRequest, httpResponse);
        if (employee != null) {
            auditService.record(employee, employee.getCompany() != null
                    ? employee.getCompany().getId() : null,
                AuditAction.LOGOUT, "USER", employee.getId().toString(),
                "Browser session ended", httpRequest);
        }
        return ResponseEntity.ok(new ApiResponse(true, "Logged out successfully", null));
    }

    private String portalForRole(Role role) {
        return switch (role) {
            case SUPER_ADMIN -> "/platform/login";
            case ADMIN -> "/admin/login";
            case MANAGER -> "/manager/login";
            case EMPLOYEE -> "/employee/login";
        };
    }

    private String safeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
