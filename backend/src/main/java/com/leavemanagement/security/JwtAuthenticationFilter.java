package com.leavemanagement.security;

import com.leavemanagement.entity.Employee;
import com.leavemanagement.enums.Role;
import com.leavemanagement.repository.EmployeeRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final EmployeeRepository employeeRepository;
    private final AuthCookieService authCookieService;

    public JwtAuthenticationFilter(JwtService jwtService,
                                   EmployeeRepository employeeRepository,
                                   AuthCookieService authCookieService) {
        this.jwtService = jwtService;
        this.employeeRepository = employeeRepository;
        this.authCookieService = authCookieService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        String token = null;
        boolean fromCookie = false;

        if (header != null && header.startsWith("Bearer ")) {
            token = header.substring(7);
        } else {
            token = authCookieService.readAuthToken(request);
            fromCookie = token != null;
        }

        if (token != null) {
            try {
                Claims claims = jwtService.parseToken(token);
                String email = claims.getSubject();

                // Re-read the account so role changes, password changes, and
                // company suspensions take effect immediately, even for tokens
                // issued earlier.
                Employee employee = employeeRepository.findByEmail(email).orElse(null);
                if (employee != null
                    && isAccountUsable(employee)
                    && tokenVersionMatches(claims, employee)) {
                    UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(
                            email, null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + employee.getRole().name())));
                    auth.setDetails(claims);

                    SecurityContextHolder.getContext().setAuthentication(auth);
                } else if (fromCookie) {
                    authCookieService.clearAuthCookie(request, response);
                }
            } catch (JwtException | IllegalArgumentException e) {
                if (fromCookie) {
                    authCookieService.clearAuthCookie(request, response);
                }
            }
        }

        filterChain.doFilter(request, response);
    }

    private boolean tokenVersionMatches(Claims claims, Employee employee) {
        Integer tokenVersion = claims.get("ver", Integer.class);
        int issuedVersion = tokenVersion == null ? 0 : tokenVersion;
        return issuedVersion == employee.tokenVersionValue();
    }

    private boolean isAccountUsable(Employee employee) {
        if (employee.isDeleted()) {
            return false;
        }
        if (employee.getRole() == Role.SUPER_ADMIN) {
            return true;
        }
        return employee.getCompany() != null && employee.getCompany().isActive();
    }
}
