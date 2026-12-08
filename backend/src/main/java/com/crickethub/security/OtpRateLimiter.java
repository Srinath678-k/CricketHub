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
    private static final int MAX_TRACKED_KEYS = 5000;

    private final Map<String, Deque<Instant>> phoneRequests = new ConcurrentHashMap<>();
    private final Map<String, Deque<Instant>> ipRequests = new ConcurrentHashMap<>();

    public void checkAndRecord(String normalizedPhone, String clientIp) {
        if (phoneRequests.size() >= MAX_TRACKED_KEYS) {
            evictExpired(phoneRequests);
        }
        if (ipRequests.size() >= MAX_TRACKED_KEYS) {
            evictExpired(ipRequests);
        }
        enforceWindow(phoneRequests, normalizedPhone, MAX_PHONE_REQUESTS,
            "Too many OTP requests for this mobile number. Please wait before trying again.");
        if (clientIp != null && !clientIp.isBlank()) {
            enforceWindow(ipRequests, clientIp, MAX_IP_REQUESTS,
                "Too many OTP requests from this network. Please wait before trying again.");
        }
    }

    private void evictExpired(Map<String, Deque<Instant>> store) {
        Instant cutoff = Instant.now().minusSeconds(WINDOW_SECONDS);
        for (Map.Entry<String, Deque<Instant>> entry : store.entrySet()) {
            Deque<Instant> q = entry.getValue();
            synchronized (q) {
                while (!q.isEmpty() && q.peekFirst().isBefore(cutoff)) {
                    q.pollFirst();
                }
                if (q.isEmpty()) {
                    store.remove(entry.getKey(), q);
                }
            }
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
