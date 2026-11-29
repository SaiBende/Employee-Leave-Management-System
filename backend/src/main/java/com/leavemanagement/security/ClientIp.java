package com.leavemanagement.security;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Resolves the client address. The backend is not exposed directly; Caddy and
 * nginx set X-Real-IP / X-Forwarded-For. Caddy overwrites X-Real-IP with the
 * immediate peer, so it is the most trustworthy value here.
 */
public final class ClientIp {

    private ClientIp() {
    }

    public static String of(HttpServletRequest request) {
        if (request == null) {
            return "unknown";
        }

        String realIp = sanitize(request.getHeader("X-Real-IP"));
        if (realIp != null) {
            return realIp;
        }

        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            String[] hops = forwarded.split(",");
            // Caddy appends the real peer as the last hop.
            String candidate = sanitize(hops[hops.length - 1]);
            if (candidate != null) {
                return candidate;
            }
        }

        String remote = sanitize(request.getRemoteAddr());
        return remote != null ? remote : "unknown";
    }

    private static String sanitize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty() || trimmed.length() > 45) {
            return null;
        }
        return trimmed.matches("[0-9a-fA-F:.]+") ? trimmed : null;
    }
}
