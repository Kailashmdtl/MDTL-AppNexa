package com.mdtl.appforge.runtime.security;

import com.mdtl.appforge.runtime.exception.PublicAccessException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Simple in-memory fixed-window limiter (per key, e.g. "login:" + client IP), per service instance.
 * Default 10 requests per minute ({@code appforge.public.rate-limit-per-minute}).
 */
@Component
public class RateLimiter {

    private static final long WINDOW_MS = 60_000L;
    private static final int MAX_KEYS = 100_000;

    private final int limit;
    private final Clock clock;
    private final ConcurrentMap<String, Window> windows = new ConcurrentHashMap<>();

    @Autowired
    public RateLimiter(@Value("${appforge.public.rate-limit-per-minute:10}") int limit) {
        this(limit, Clock.systemUTC());
    }

    RateLimiter(int limit, Clock clock) {
        this.limit = limit;
        this.clock = clock;
    }

    public static RateLimiter of(int limit, Clock clock) {
        return new RateLimiter(limit, clock);
    }

    /** Counts one request for the key; throws 429 when the limit of the current minute is exceeded. */
    public void check(String key) {
        long now = clock.millis();
        if (windows.size() > MAX_KEYS) {
            windows.entrySet().removeIf(e -> now - e.getValue().start >= WINDOW_MS);
        }
        Window w = windows.compute(key, (k, old) -> old == null || now - old.start >= WINDOW_MS
                ? new Window(now, 1) : new Window(old.start, old.count + 1));
        if (w.count > limit) {
            throw PublicAccessException.tooManyRequests("Too many attempts, try again in a minute");
        }
    }

    private record Window(long start, int count) {
    }
}
