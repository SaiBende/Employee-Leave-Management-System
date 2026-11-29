package com.leavemanagement.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class AuthCookieService {

    public static final String AUTH_COOKIE = "ems_session";

    private final Duration lifetime;

    public AuthCookieService(@Value("${jwt.expiration}") long expirationMs) {
        this.lifetime = Duration.ofMillis(expirationMs);
    }

    public void setAuthCookie(HttpServletRequest request,
                              HttpServletResponse response,
                              String token) {
        ResponseCookie cookie = ResponseCookie.from(AUTH_COOKIE, token)
            .httpOnly(true)
            .secure(isSecure(request))
            .path("/")
            .sameSite("Lax")
            .maxAge(lifetime)
            .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    public void clearAuthCookie(HttpServletRequest request, HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(AUTH_COOKIE, "")
            .httpOnly(true)
            .secure(isSecure(request))
            .path("/")
            .sameSite("Lax")
            .maxAge(Duration.ZERO)
            .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    public String readAuthToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (AUTH_COOKIE.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private boolean isSecure(HttpServletRequest request) {
        if (request.isSecure()) {
            return true;
        }
        String forwardedProto = request.getHeader("X-Forwarded-Proto");
        return "https".equalsIgnoreCase(forwardedProto);
    }
}
