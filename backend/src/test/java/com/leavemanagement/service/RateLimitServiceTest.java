package com.leavemanagement.service;

import com.leavemanagement.exception.TooManyRequestsException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RateLimitServiceTest {

    private RateLimitService service(int loginIpLimit,
                                     int loginAccountLimit,
                                     int signupLimit,
                                     int setupLimit,
                                     int passwordLimit) {
        return new RateLimitService(
            loginIpLimit, 300,
            loginAccountLimit, 900,
            signupLimit, 3600,
            setupLimit, 3600,
            passwordLimit, 900
        );
    }

    @Test
    void blocksLoginAfterAccountFailureLimit() {
        RateLimitService service = service(100, 2, 5, 5, 5);

        service.recordLoginFailure("user@example.com");
        service.recordLoginFailure("USER@example.com ");

        assertThatThrownBy(() -> service.assertLoginAllowed("10.0.0.1", "User@Example.com"))
            .isInstanceOf(TooManyRequestsException.class)
            .hasMessageContaining("account");
    }

    @Test
    void successfulLoginClearsAccountFailures() {
        RateLimitService service = service(100, 2, 5, 5, 5);

        service.recordLoginFailure("user@example.com");
        service.recordLoginFailure("user@example.com");
        service.clearLoginFailures("user@example.com");

        assertThatCode(() -> service.assertLoginAllowed("10.0.0.1", "user@example.com"))
            .doesNotThrowAnyException();
    }

    @Test
    void blocksLoginAfterIpAttemptLimit() {
        RateLimitService service = service(2, 100, 5, 5, 5);

        service.recordLoginAttempt("10.0.0.1");
        service.recordLoginAttempt("10.0.0.1");

        assertThatThrownBy(() -> service.assertLoginAllowed("10.0.0.1", "other@example.com"))
            .isInstanceOf(TooManyRequestsException.class)
            .hasMessageContaining("network");
    }

    @Test
    void limitsSignupAndSetupPerIp() {
        RateLimitService service = service(100, 100, 1, 1, 5);

        service.recordSignup("10.0.0.2");
        assertThatThrownBy(() -> service.assertSignupAllowed("10.0.0.2"))
            .isInstanceOf(TooManyRequestsException.class);

        service.recordSetup("10.0.0.3");
        assertThatThrownBy(() -> service.assertSetupAllowed("10.0.0.3"))
            .isInstanceOf(TooManyRequestsException.class);
    }

    @Test
    void rateLimitCarriesPositiveRetryAfter() {
        RateLimitService service = service(100, 1, 5, 5, 5);
        service.recordLoginFailure("user@example.com");

        assertThatThrownBy(() -> service.assertLoginAllowed("10.0.0.1", "user@example.com"))
            .isInstanceOfSatisfying(TooManyRequestsException.class,
                exception -> assertThat(exception.getRetryAfterSeconds()).isPositive());
    }

    @Test
    void blocksRepeatedPasswordChangeFailures() {
        RateLimitService service = service(100, 100, 5, 5, 2);

        service.recordPasswordChangeFailure("user@example.com");
        service.recordPasswordChangeFailure("user@example.com");

        assertThatThrownBy(() -> service.assertPasswordChangeAllowed("user@example.com"))
            .isInstanceOf(TooManyRequestsException.class);
    }
}
