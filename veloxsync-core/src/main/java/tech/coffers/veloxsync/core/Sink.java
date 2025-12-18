package tech.coffers.veloxsync.core;

import java.util.List;

/**
 * Data sink interface for writing records.
 * 
 * <p>
 * Implementations of this interface are responsible for:
 * <ul>
 * <li>Connecting to the target destination</li>
 * <li>Writing records individually or in batches</li>
 * <li>Handling retries and error reporting</li>
 * </ul>
 *
 * <p>
 * Sinks should be thread-safe for concurrent writes from virtual threads.
 *
 * @param <C> The configuration type for this sink
 * @author VeloxSync Team
 * @since 1.0.0
 */
public interface Sink<C extends SinkConfig> extends AutoCloseable {

    /**
     * Initializes the sink with the given configuration.
     *
     * @param config The sink configuration
     * @throws SinkException if initialization fails
     */
    void init(C config) throws SinkException;

    /**
     * Writes a single record to the sink.
     *
     * @param record The record to write
     * @throws SinkException if writing fails
     */
    void write(Record record) throws SinkException;

    /**
     * Writes a batch of records to the sink.
     * 
     * <p>
     * Batch writes are preferred for performance. Implementations
     * should handle partial failures appropriately.
     *
     * @param records The batch of records to write
     * @return WriteResult containing success/failure information
     * @throws SinkException if the entire batch fails
     */
    WriteResult writeBatch(List<Record> records) throws SinkException;

    /**
     * Flushes any buffered records to the sink.
     *
     * @throws SinkException if flushing fails
     */
    void flush() throws SinkException;

    /**
     * Returns the name of this sink type.
     */
    String getSinkType();

    /**
     * Closes the sink and releases any resources.
     */
    @Override
    void close();

    /**
     * Result of a batch write operation.
     */
    record WriteResult(
            int successCount,
            int failureCount,
            List<FailedRecord> failedRecords) {
        public static WriteResult success(int count) {
            return new WriteResult(count, 0, List.of());
        }

        public static WriteResult failure(List<FailedRecord> failed) {
            return new WriteResult(0, failed.size(), failed);
        }

        public boolean isFullSuccess() {
            return failureCount == 0;
        }
    }

    /**
     * A record that failed to write, with the reason.
     */
    record FailedRecord(Record record, String reason, Throwable cause) {
    }
}
