package tech.coffers.veloxsync.engine.failsafe;

import tech.coffers.veloxsync.core.Record;

/**
 * Exponential backoff retry policy implementation.
 * 
 * <p>
 * Delays increase exponentially with each retry attempt:
 * delay = min(initialDelay * 2^(retryCount), maxDelay)
 *
 * @author VeloxSync Team
 * @since 1.0.0
 */
public class ExponentialBackoffRetry implements RetryPolicy {

    private final int maxRetries;
    private final long initialDelayMs;
    private final long maxDelayMs;

    public ExponentialBackoffRetry(int maxRetries, long initialDelayMs, long maxDelayMs) {
        if (maxRetries < 0) {
            throw new IllegalArgumentException("maxRetries must be non-negative");
        }
        if (initialDelayMs <= 0) {
            throw new IllegalArgumentException("initialDelayMs must be positive");
        }
        if (maxDelayMs < initialDelayMs) {
            throw new IllegalArgumentException("maxDelayMs must be >= initialDelayMs");
        }
        this.maxRetries = maxRetries;
        this.initialDelayMs = initialDelayMs;
        this.maxDelayMs = maxDelayMs;
    }

    @Override
    public boolean shouldRetry(Record record) {
        return record.metadata().retryCount() < maxRetries;
    }

    @Override
    public long getDelayMs(Record record) {
        int retryCount = record.metadata().retryCount();
        long delay = initialDelayMs * (1L << retryCount); // 2^retryCount
        return Math.min(delay, maxDelayMs);
    }

    @Override
    public int getMaxRetries() {
        return maxRetries;
    }
}
