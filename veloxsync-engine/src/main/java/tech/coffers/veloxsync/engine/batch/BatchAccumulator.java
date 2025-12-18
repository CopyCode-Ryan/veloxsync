package tech.coffers.veloxsync.engine.batch;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Batch accumulator for efficient sink writes.
 * 
 * <p>
 * Collects records from a queue and releases them as batches when either:
 * <ul>
 * <li>Batch size threshold is reached (e.g., 500 records)</li>
 * <li>Max wait time elapsed (e.g., 200ms) - prevents stalling on low
 * volume</li>
 * </ul>
 *
 * <p>
 * This improves throughput by reducing the overhead of individual writes.
 *
 * @param <T> The type of records being accumulated
 * @author VeloxSync Team
 * @since 1.0.0
 */
public class BatchAccumulator<T> {

    private static final Logger log = LoggerFactory.getLogger(BatchAccumulator.class);

    private final int batchSize;
    private final Duration maxWait;
    private final List<T> buffer;

    /**
     * Creates a batch accumulator with specified thresholds.
     *
     * @param batchSize Maximum batch size before flush
     * @param maxWait   Maximum time to wait before flush
     */
    public BatchAccumulator(int batchSize, Duration maxWait) {
        if (batchSize <= 0) {
            throw new IllegalArgumentException("Batch size must be positive");
        }
        if (maxWait == null || maxWait.isNegative()) {
            throw new IllegalArgumentException("Max wait must be non-negative");
        }
        this.batchSize = batchSize;
        this.maxWait = maxWait;
        this.buffer = new ArrayList<>(batchSize);
    }

    /**
     * Creates a batch accumulator with default values (500 records, 200ms).
     */
    public static <T> BatchAccumulator<T> withDefaults() {
        return new BatchAccumulator<>(500, Duration.ofMillis(200));
    }

    /**
     * Drains records from the queue into a batch.
     * 
     * <p>
     * This method blocks until either:
     * <ul>
     * <li>batchSize records are collected</li>
     * <li>maxWait time has elapsed since first record</li>
     * <li>Queue is marked complete and empty</li>
     * </ul>
     *
     * @param queue      The source queue to drain from
     * @param isComplete Supplier indicating if the source is complete
     * @return A batch of records, or empty list if queue is complete
     */
    public List<T> drain(BlockingQueue<T> queue, java.util.function.BooleanSupplier isComplete) {
        buffer.clear();

        long deadline = System.currentTimeMillis() + maxWait.toMillis();

        while (buffer.size() < batchSize) {
            long remainingMs = deadline - System.currentTimeMillis();

            // Check if we've exceeded max wait time
            if (remainingMs <= 0 && !buffer.isEmpty()) {
                log.trace("Max wait time reached, flushing {} records", buffer.size());
                break;
            }

            try {
                // Use poll with timeout to respect max wait
                T item = queue.poll(
                        Math.max(1, Math.min(remainingMs, 50)), // Poll in 50ms chunks
                        TimeUnit.MILLISECONDS);

                if (item != null) {
                    buffer.add(item);
                    // Reset deadline on first item
                    if (buffer.size() == 1) {
                        deadline = System.currentTimeMillis() + maxWait.toMillis();
                    }
                } else if (isComplete.getAsBoolean() && queue.isEmpty()) {
                    // Source complete and queue empty
                    break;
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        if (!buffer.isEmpty()) {
            log.trace("Drained batch of {} records", buffer.size());
        }

        return new ArrayList<>(buffer);
    }

    /**
     * Simple drain without completion check (for testing).
     */
    public List<T> drain(BlockingQueue<T> queue) {
        return drain(queue, () -> false);
    }

    public int getBatchSize() {
        return batchSize;
    }

    public Duration getMaxWait() {
        return maxWait;
    }
}
