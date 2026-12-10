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
public class LoginRateLimiter {

    private static final int MAX_ATTEMPTS = 5;
    private static final long WINDOW_SECONDS = 60;
    private static final int MAX_TRACKED_KEYS = 5000;

    private final Map<String, Deque<Instant>> attemptsByKey = new ConcurrentHashMap<>();

    public void checkAllowed(String key) {
        ensureCapacity();
        Deque<Instant> queue = attemptsByKey.computeIfAbsent(key, k -> new ArrayDeque<>());
        Instant cutoff = Instant.now().minusSeconds(WINDOW_SECONDS);
        synchronized (queue) {
            while (!queue.isEmpty() && queue.peekFirst().isBefore(cutoff)) {
                queue.pollFirst();
            }
            if (queue.size() >= MAX_ATTEMPTS) {
                throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Too many failed login attempts. Please wait 60 seconds and try again."
                );
            }
        }
    }

    public void checkAndRecord(String key, String tooManyMessage) {
        ensureCapacity();
        Deque<Instant> queue = attemptsByKey.computeIfAbsent(key, k -> new ArrayDeque<>());
        Instant now = Instant.now();
        Instant cutoff = now.minusSeconds(WINDOW_SECONDS);
        synchronized (queue) {
            while (!queue.isEmpty() && queue.peekFirst().isBefore(cutoff)) {
                queue.pollFirst();
            }
            if (queue.size() >= MAX_ATTEMPTS) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, tooManyMessage);
            }
            queue.addLast(now);
        }
    }

    public void recordFailure(String key) {
        ensureCapacity();
        Deque<Instant> queue = attemptsByKey.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (queue) {
            queue.addLast(Instant.now());
        }
    }

    private void ensureCapacity() {
        if (attemptsByKey.size() >= MAX_TRACKED_KEYS) {
            evictExpired();
            if (attemptsByKey.size() >= MAX_TRACKED_KEYS) {
                attemptsByKey.clear();
            }
        }
    }

    public void clear(String key) {
        attemptsByKey.remove(key);
    }

    private void evictExpired() {
        Instant cutoff = Instant.now().minusSeconds(WINDOW_SECONDS);
        for (Map.Entry<String, Deque<Instant>> entry : attemptsByKey.entrySet()) {
            Deque<Instant> q = entry.getValue();
            synchronized (q) {
                while (!q.isEmpty() && q.peekFirst().isBefore(cutoff)) {
                    q.pollFirst();
                }
                if (q.isEmpty()) {
                    attemptsByKey.remove(entry.getKey(), q);
                }
            }
        }
    }
}
