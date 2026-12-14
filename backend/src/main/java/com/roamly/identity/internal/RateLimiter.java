package com.roamly.identity.internal;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/** Sliding-window counter held in memory, which is enough while the app runs as one instance. */
@Component
class RateLimiter {

    private static final int PRUNE_ABOVE = 10_000;
    private static final Duration LONGEST_WINDOW = Duration.ofHours(1);

    private final Map<String, Deque<Instant>> hits = new ConcurrentHashMap<>();
    private final Clock clock = Clock.systemUTC();

    /** Records an attempt and reports whether it is within the limit. */
    boolean tryAcquire(String key, int limit, Duration window) {
        Instant now = clock.instant();
        prune(now);
        boolean[] allowed = {false};
        hits.compute(key, (ignored, previous) -> {
            Deque<Instant> times = previous == null ? new ArrayDeque<>() : previous;
            while (!times.isEmpty() && times.peekFirst().isBefore(now.minus(window))) {
                times.pollFirst();
            }
            if (times.size() < limit) {
                times.addLast(now);
                allowed[0] = true;
            }
            return times;
        });
        return allowed[0];
    }

    void reset(String key) {
        hits.remove(key);
    }

    private void prune(Instant now) {
        if (hits.size() <= PRUNE_ABOVE) {
            return;
        }
        Instant cutoff = now.minus(LONGEST_WINDOW);
        hits.keySet()
                .forEach(key -> hits.computeIfPresent(
                        key, (ignored, times) -> times.peekLast().isBefore(cutoff) ? null : times));
    }
}
