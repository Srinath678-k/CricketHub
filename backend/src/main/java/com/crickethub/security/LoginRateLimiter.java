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

    private final Map<String, Deque<Instant>> attemptsByKey = new ConcurrentHashMap<>();

    public void checkAllowed(String key) {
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

    public void recordFailure(String key) {
        Deque<Instant> queue = attemptsByKey.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (queue) {
            queue.addLast(Instant.now());
        }
    }

    public void clear(String key) {
        attemptsByKey.remove(key);
    }
}
