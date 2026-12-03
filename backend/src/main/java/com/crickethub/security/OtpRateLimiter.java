package com.crickethub.security;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class OtpRateLimiter {

    private static final int MAX_PHONE_REQUESTS = 5;
    private static final int MAX_IP_REQUESTS = 15;
    private static final long WINDOW_SECONDS = 900; // 15 minutes

    private final Map<String, Deque<Instant>> phoneRequests = new ConcurrentHashMap<>();
    private final Map<String, Deque<Instant>> ipRequests = new ConcurrentHashMap<>();

    public void checkAndRecord(String normalizedPhone, String clientIp) {
        enforceWindow(phoneRequests, normalizedPhone, MAX_PHONE_REQUESTS,
            "Too many OTP requests for this mobile number. Please wait before trying again.");
        if (clientIp != null && !clientIp.isBlank()) {
            enforceWindow(ipRequests, clientIp, MAX_IP_REQUESTS,
                "Too many OTP requests from this network. Please wait before trying again.");
        }
    }

    private void enforceWindow(
        Map<String, Deque<Instant>> store,
        String key,
        int maxRequests,
        String message
    ) {
        Deque<Instant> queue = store.computeIfAbsent(key, k -> new ArrayDeque<>());
        Instant now = Instant.now();
        Instant cutoff = now.minusSeconds(WINDOW_SECONDS);
        synchronized (queue) {
            while (!queue.isEmpty() && queue.peekFirst().isBefore(cutoff)) {
                queue.pollFirst();
            }
            if (queue.size() >= maxRequests) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, message);
            }
            queue.addLast(now);
        }
    }
}
