package DuelCode_Backend.service;

import DuelCode_Backend.exception.RateLimitException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-user execution rate limiter (sliding window, in-memory). Limits how many
 * code-execution requests a user can make per minute. No external dependencies.
 */
@Service
public class ExecutionRateLimiter {

    private final int maxPerMinute;
    private final ConcurrentHashMap<String, Deque<Long>> windows = new ConcurrentHashMap<>();

    public ExecutionRateLimiter(@Value("${duelcode.rate-limit.executions-per-minute:30}") int maxPerMinute) {
        this.maxPerMinute = Math.max(1, maxPerMinute);
    }

    /** @throws RateLimitException if the user exceeded the window. */
    public void checkAndRecord(String userKey) {
        String key = userKey == null ? "anonymous" : userKey;
        long now = System.currentTimeMillis();
        long windowStart = now - 60_000L;
        Deque<Long> deque = windows.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (deque) {
            while (!deque.isEmpty() && deque.peekFirst() < windowStart) deque.pollFirst();
            if (deque.size() >= maxPerMinute) {
                throw new RateLimitException("Execution rate limit exceeded: max "
                    + maxPerMinute + " executions per minute. Try again shortly.");
            }
            deque.addLast(now);
        }
    }

    public int getMaxPerMinute() { return maxPerMinute; }
}
