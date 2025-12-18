package tech.coffers.veloxsync.engine.failsafe;

import tech.coffers.veloxsync.core.Record;

/**
 * Retry policy interface for failed operations.
 * 
 * @author VeloxSync Team
 * @since 1.0.0
 */
public interface RetryPolicy {

    /**
     * Determines whether a failed record should be retried.
     *
     * @param record The failed record
     * @return true if the record should be retried
     */
    boolean shouldRetry(Record record);

    /**
     * Returns the delay before the next retry attempt.
     *
     * @param record The failed record
     * @return Delay in milliseconds
     */
    long getDelayMs(Record record);

    /**
     * Returns the maximum number of retry attempts.
     */
    int getMaxRetries();

    /**
     * Creates an exponential backoff retry policy.
     *
     * @param maxRetries Maximum retry attempts
     * @return A new RetryPolicy with exponential backoff
     */
    static RetryPolicy exponentialBackoff(int maxRetries) {
        return new ExponentialBackoffRetry(maxRetries, 100, 10000);
    }

    /**
     * Creates an exponential backoff retry policy with custom delays.
     *
     * @param maxRetries     Maximum retry attempts
     * @param initialDelayMs Initial delay in milliseconds
     * @param maxDelayMs     Maximum delay in milliseconds
     * @return A new RetryPolicy with exponential backoff
     */
    static RetryPolicy exponentialBackoff(int maxRetries, long initialDelayMs, long maxDelayMs) {
        return new ExponentialBackoffRetry(maxRetries, initialDelayMs, maxDelayMs);
    }

    /**
     * Creates a fixed delay retry policy.
     *
     * @param maxRetries Maximum retry attempts
     * @param delayMs    Fixed delay between retries
     * @return A new RetryPolicy with fixed delay
     */
    static RetryPolicy fixedDelay(int maxRetries, long delayMs) {
        return new RetryPolicy() {
            @Override
            public boolean shouldRetry(Record record) {
                return record.metadata().retryCount() < maxRetries;
            }

            @Override
            public long getDelayMs(Record record) {
                return delayMs;
            }

            @Override
            public int getMaxRetries() {
                return maxRetries;
            }
        };
    }

    /**
     * Creates a no-retry policy.
     */
    static RetryPolicy noRetry() {
        return new RetryPolicy() {
            @Override
            public boolean shouldRetry(Record record) {
                return false;
            }

            @Override
            public long getDelayMs(Record record) {
                return 0;
            }

            @Override
            public int getMaxRetries() {
                return 0;
            }
        };
    }
}
