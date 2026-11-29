package com.leavemanagement.security;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final String SECRET =
        "test-secret-key-that-is-definitely-longer-than-32-bytes";

    private final JwtService jwtService = new JwtService(SECRET, 60_000);

    @Test
    void embedsTokenVersionAndIdentityClaims() {
        String token = jwtService.generateToken(
            "user@example.com", 42L, "ADMIN", 7L, 3);

        Claims claims = jwtService.parseToken(token);

        assertThat(claims.getSubject()).isEqualTo("user@example.com");
        assertThat(claims.get("userId", Long.class)).isEqualTo(42L);
        assertThat(claims.get("role", String.class)).isEqualTo("ADMIN");
        assertThat(claims.get("companyId", Long.class)).isEqualTo(7L);
        assertThat(claims.get("ver", Integer.class)).isEqualTo(3);
        assertThat(jwtService.isValid(token)).isTrue();
    }

    @Test
    void rejectsTamperedTokens() {
        String token = jwtService.generateToken(
            "user@example.com", 1L, "EMPLOYEE", 1L, 0);

        String tampered = token.substring(0, token.length() - 2) + "xx";

        assertThat(jwtService.isValid(tampered)).isFalse();
    }

    @Test
    void treatsVersionZeroAsDefaultForLegacyTokens() {
        String token = jwtService.generateToken(
            "legacy@example.com", 2L, "EMPLOYEE", 1L, 0);

        assertThat(jwtService.parseToken(token).get("ver", Integer.class)).isZero();
    }
}
