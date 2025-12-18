package tech.coffers.veloxsync.core;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/**
 * Core data record abstraction for VeloxSync.
 * 
 * <p>
 * A Record represents a single unit of data being synchronized, containing:
 * <ul>
 * <li>A unique key for identification and deduplication</li>
 * <li>The actual data payload as key-value pairs</li>
 * <li>Metadata for tracking and auditing</li>
 * </ul>
 *
 * <p>
 * Records are immutable to ensure thread-safety when processed by virtual
 * threads.
 *
 * @author VeloxSync Team
 * @since 1.0.0
 */
public record Record(
        String key,
        Map<String, Object> data,
        Metadata metadata) {

    /**
     * Creates a new Record with validation.
     */
    public Record {
        Objects.requireNonNull(key, "Record key cannot be null");
        Objects.requireNonNull(data, "Record data cannot be null");
        data = Map.copyOf(data); // Ensure immutability
        if (metadata == null) {
            metadata = Metadata.now();
        }
    }

    /**
     * Creates a simple record with just key and data.
     */
    public static Record of(String key, Map<String, Object> data) {
        return new Record(key, data, Metadata.now());
    }

    /**
     * Metadata for tracking record lifecycle.
     */
    public record Metadata(
            Instant timestamp,
            String source,
            int retryCount,
            Map<String, String> headers) {
        public static Metadata now() {
            return new Metadata(Instant.now(), null, 0, Map.of());
        }

        public Metadata withRetryIncrement() {
            return new Metadata(this.timestamp, this.source, this.retryCount + 1, this.headers);
        }

        public Metadata withSource(String source) {
            return new Metadata(this.timestamp, source, this.retryCount, this.headers);
        }
    }
}
