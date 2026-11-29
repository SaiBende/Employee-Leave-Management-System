package com.leavemanagement.service;

import com.leavemanagement.exception.TooManyRequestsException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * In-memory sliding-window limiter for authentication endpoints. The
 * application runs as a single backend instance, so this is sufficient and
 * avoids another infrastructure dependency. A restart clears the counters.
 */
@Service
public class RateLimitService {

    private static final String LOGIN_IP = "login-ip:";
    private static final String LOGIN_ACCOUNT = "login-account:";
    private static final String SIGNUP_IP = "signup-ip:";
    private static final String SETUP_IP = "setup-ip:";
    private static final String PASSWORD_ACCOUNT = "password-account:";

    private final Map<String, Deque<Long>> buckets = new ConcurrentHashMap<>();

    private final int loginIpLimit;
    private final long loginIpWindowMs;
    private final int loginAccountLimit;
    private final long loginAccountWindowMs;
    private final int signupIpLimit;
    private final long signupIpWindowMs;
    private final int setupIpLimit;
    private final long setupIpWindowMs;
    private final int passwordAccountLimit;
    private final long passwordAccountWindowMs;

    public RateLimitService(
        @Value("${app.security.login-ip-limit:30}") int loginIpLimit,
        @Value("${app.security.login-ip-window-seconds:300}") long loginIpWindowSeconds,
        @Value("${app.security.login-account-limit:5}") int loginAccountLimit,
        @Value("${app.security.login-account-window-seconds:900}") long loginAccountWindowSeconds,
        @Value("${app.security.signup-ip-limit:5}") int signupIpLimit,
        @Value("${app.security.signup-ip-window-seconds:3600}") long signupIpWindowSeconds,
        @Value("${app.security.setup-ip-limit:5}") int setupIpLimit,
        @Value("${app.security.setup-ip-window-seconds:3600}") long setupIpWindowSeconds,
        @Value("${app.security.password-account-limit:10}") int passwordAccountLimit,
        @Value("${app.security.password-account-window-seconds:900}") long passwordAccountWindowSeconds
    ) {
        this.loginIpLimit = loginIpLimit;
        this.loginIpWindowMs = TimeUnit.SECONDS.toMillis(loginIpWindowSeconds);
        this.loginAccountLimit = loginAccountLimit;
        this.loginAccountWindowMs = TimeUnit.SECONDS.toMillis(loginAccountWindowSeconds);
        this.signupIpLimit = signupIpLimit;
        this.signupIpWindowMs = TimeUnit.SECONDS.toMillis(signupIpWindowSeconds);
        this.setupIpLimit = setupIpLimit;
        this.setupIpWindowMs = TimeUnit.SECONDS.toMillis(setupIpWindowSeconds);
        this.passwordAccountLimit = passwordAccountLimit;
        this.passwordAccountWindowMs = TimeUnit.SECONDS.toMillis(passwordAccountWindowSeconds);
    }

    public void assertLoginAllowed(String ip, String email) {
        assertAllowed(LOGIN_IP + safe(ip), loginIpLimit, loginIpWindowMs,
            "Too many login attempts from this network. Try again later.");
        assertAllowed(LOGIN_ACCOUNT + normalize(email), loginAccountLimit, loginAccountWindowMs,
            "Too many failed login attempts for this account. Try again later.");
    }

    public void recordLoginAttempt(String ip) {
        record(LOGIN_IP + safe(ip), loginIpWindowMs);
    }

    public void recordLoginFailure(String email) {
        record(LOGIN_ACCOUNT + normalize(email), loginAccountWindowMs);
    }

    public void clearLoginFailures(String email) {
        buckets.remove(LOGIN_ACCOUNT + normalize(email));
    }

    public void assertSignupAllowed(String ip) {
        assertAllowed(SIGNUP_IP + safe(ip), signupIpLimit, signupIpWindowMs,
            "Too many company signup attempts. Try again later.");
    }

    public void recordSignup(String ip) {
        record(SIGNUP_IP + safe(ip), signupIpWindowMs);
    }

    public void assertSetupAllowed(String ip) {
        assertAllowed(SETUP_IP + safe(ip), setupIpLimit, setupIpWindowMs,
            "Too many setup attempts. Try again later.");
    }

    public void recordSetup(String ip) {
        record(SETUP_IP + safe(ip), setupIpWindowMs);
    }

    public void assertPasswordChangeAllowed(String email) {
        assertAllowed(PASSWORD_ACCOUNT + normalize(email), passwordAccountLimit,
            passwordAccountWindowMs,
            "Too many password change attempts. Try again later.");
    }

    public void recordPasswordChangeFailure(String email) {
        record(PASSWORD_ACCOUNT + normalize(email), passwordAccountWindowMs);
    }

    public void clearPasswordChangeFailures(String email) {
        buckets.remove(PASSWORD_ACCOUNT + normalize(email));
    }

    private void assertAllowed(String key, int limit, long windowMs, String message) {
        Deque<Long> bucket = bucket(key);
        long now = System.currentTimeMillis();
        long retryAfterSeconds;
        synchronized (bucket) {
            prune(bucket, windowMs, now);
            if (bucket.size() < limit) {
                return;
            }
            long waitMs = bucket.peekFirst() + windowMs - now;
            retryAfterSeconds = Math.max(1, (waitMs + 999) / 1000);
        }
        throw new TooManyRequestsException(message, retryAfterSeconds);
    }

    private void record(String key, long windowMs) {
        Deque<Long> bucket = bucket(key);
        long now = System.currentTimeMillis();
        synchronized (bucket) {
            prune(bucket, windowMs, now);
            bucket.addLast(now);
        }
        cleanupIfNeeded();
    }

    private Deque<Long> bucket(String key) {
        return buckets.computeIfAbsent(key, ignored -> new ArrayDeque<>());
    }

    private void prune(Deque<Long> bucket, long windowMs, long now) {
        long cutoff = now - windowMs;
        while (!bucket.isEmpty() && bucket.peekFirst() < cutoff) {
            bucket.removeFirst();
        }
    }

    private void cleanupIfNeeded() {
        if (buckets.size() < 10_000) {
            return;
        }
        long now = System.currentTimeMillis();
        buckets.entrySet().removeIf(entry -> {
            Deque<Long> bucket = entry.getValue();
            synchronized (bucket) {
                prune(bucket, loginAccountWindowMs, now);
                return bucket.isEmpty();
            }
        });
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "unknown" : value;
    }
}
