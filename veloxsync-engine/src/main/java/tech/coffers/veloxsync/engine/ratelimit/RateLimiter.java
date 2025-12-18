package tech.coffers.veloxsync.engine.ratelimit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Token bucket rate limiter for controlling throughput.
 * 
 * <p>
 * This implementation uses a token bucket algorithm to limit the rate
 * of operations. Tokens are replenished at a fixed rate, and operations
 * consume tokens.
 *
 * <p>
 * <b>Why Rate Limiting?</b>
 * <ul>
 * <li>Prevents overwhelming downstream systems (APIs, databases)</li>
 * <li>Ensures fair resource allocation</li>
 * <li>Helps maintain system stability under load</li>
 * </ul>
 *
 * @author VeloxSync Team
 * @since 1.0.0
 */
public class RateLimiter {

    private static final Logger log = LoggerFactory.getLogger(RateLimiter.class);

    private final int permitsPerSecond;
    private final Semaphore semaphore;
    private final AtomicLong totalAcquired = new AtomicLong(0);
    private final Thread refillThread;
    private volatile boolean running = true;

    private RateLimiter(int permitsPerSecond) {
        this.permitsPerSecond = permitsPerSecond;
        this.semaphore = new Semaphore(permitsPerSecond);

        // Start refill thread
        this.refillThread = Thread.ofVirtual().name("rate-limiter-refill").start(this::refillLoop);
    }

    /**
     * Creates a rate limiter with the specified permits per second.
     *
     * @param permitsPerSecond Maximum operations per second
     * @return A new RateLimiter instance
     */
    public static RateLimiter create(int permitsPerSecond) {
        if (permitsPerSecond <= 0) {
            throw new IllegalArgumentException("Permits per second must be positive");
        }
        return new RateLimiter(permitsPerSecond);
    }

    /**
     * Creates an unlimited rate limiter (no-op).
     */
    public static RateLimiter unlimited() {
        return new RateLimiter(Integer.MAX_VALUE) {
            @Override
            public void acquire(int permits) {
                // No-op for unlimited
            }
        };
    }

    /**
     * Acquires a single permit, blocking if necessary.
     */
    public void acquire() {
        acquire(1);
    }

    /**
     * Acquires the specified number of permits, blocking if necessary.
     *
     * @param permits Number of permits to acquire
     */
    public void acquire(int permits) {
        try {
            semaphore.acquire(permits);
            totalAcquired.addAndGet(permits);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Rate limiter interrupted", e);
        }
    }

    /**
     * Tries to acquire a permit without blocking.
     *
     * @return true if permit was acquired, false otherwise
     */
    public boolean tryAcquire() {
        return tryAcquire(1);
    }

    /**
     * Tries to acquire permits without blocking.
     *
     * @param permits Number of permits to acquire
     * @return true if permits were acquired, false otherwise
     */
    public boolean tryAcquire(int permits) {
        boolean acquired = semaphore.tryAcquire(permits);
        if (acquired) {
            totalAcquired.addAndGet(permits);
        }
        return acquired;
    }

    /**
     * Tries to acquire permits with a timeout.
     *
     * @param permits Number of permits to acquire
     * @param timeout Maximum time to wait
     * @param unit    Time unit
     * @return true if permits were acquired within timeout
     */
    public boolean tryAcquire(int permits, long timeout, TimeUnit unit) {
        try {
            boolean acquired = semaphore.tryAcquire(permits, timeout, unit);
            if (acquired) {
                totalAcquired.addAndGet(permits);
            }
            return acquired;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * Returns the number of available permits.
     */
    public int availablePermits() {
        return semaphore.availablePermits();
    }

    /**
     * Returns the total number of permits acquired.
     */
    public long getTotalAcquired() {
        return totalAcquired.get();
    }

    /**
     * Stops the rate limiter and releases resources.
     */
    public void shutdown() {
        running = false;
        refillThread.interrupt();
    }

    private void refillLoop() {
        long intervalMs = 1000 / Math.min(permitsPerSecond, 100); // Refill up to 100 times per second
        int permitsPerInterval = Math.max(1, permitsPerSecond / 100);

        while (running) {
            try {
                Thread.sleep(intervalMs);
                int toRelease = Math.min(permitsPerInterval, permitsPerSecond - semaphore.availablePermits());
                if (toRelease > 0) {
                    semaphore.release(toRelease);
                }
            } catch (InterruptedException e) {
                break;
            }
        }
    }
}
