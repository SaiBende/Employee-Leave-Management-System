package com.leavemanagement.security;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class AuthCookieServiceTest {

    private final AuthCookieService cookieService =
        new AuthCookieService(86_400_000L);

    @Test
    void writesHttpOnlySecureSameSiteCookie() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSecure(true);
        MockHttpServletResponse response = new MockHttpServletResponse();

        cookieService.setAuthCookie(request, response, "jwt-value");

        String setCookie = response.getHeader("Set-Cookie");
        assertThat(setCookie)
            .contains("ems_session=jwt-value")
            .contains("HttpOnly")
            .contains("Secure")
            .contains("SameSite=Lax")
            .contains("Path=/");
    }

    @Test
    void honoursForwardedProtoBehindTheProxy() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Forwarded-Proto", "https");
        MockHttpServletResponse response = new MockHttpServletResponse();

        cookieService.setAuthCookie(request, response, "jwt-value");

        assertThat(response.getHeader("Set-Cookie")).contains("Secure");
    }

    @Test
    void readsAndClearsTheSessionCookie() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie(AuthCookieService.AUTH_COOKIE, "abc"));

        assertThat(cookieService.readAuthToken(request)).isEqualTo("abc");

        MockHttpServletResponse response = new MockHttpServletResponse();
        cookieService.clearAuthCookie(request, response);

        assertThat(response.getHeader("Set-Cookie"))
            .contains("ems_session=")
            .contains("Max-Age=0");
    }
}
