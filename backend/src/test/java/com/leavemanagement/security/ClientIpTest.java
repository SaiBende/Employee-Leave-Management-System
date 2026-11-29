package com.leavemanagement.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class ClientIpTest {

    @Test
    void prefersRealIpSetByTheEdgeProxy() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("172.18.0.5");
        request.addHeader("X-Real-IP", "203.0.113.10");
        request.addHeader("X-Forwarded-For", "198.51.100.1, 203.0.113.10");

        assertThat(ClientIp.of(request)).isEqualTo("203.0.113.10");
    }

    @Test
    void usesLastForwardedHopWhenRealIpIsMissing() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("172.18.0.5");
        request.addHeader("X-Forwarded-For", "198.51.100.1, 203.0.113.10");

        assertThat(ClientIp.of(request)).isEqualTo("203.0.113.10");
    }

    @Test
    void rejectsSpoofedHeaderCharactersAndFallsBack() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("172.18.0.5");
        request.addHeader("X-Real-IP", "not an ip<script>");

        assertThat(ClientIp.of(request)).isEqualTo("172.18.0.5");
    }

    @Test
    void handlesIpv6() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Real-IP", "2001:db8::1");

        assertThat(ClientIp.of(request)).isEqualTo("2001:db8::1");
    }
}
