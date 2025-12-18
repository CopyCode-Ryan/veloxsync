package tech.coffers.veloxsync.engine.failsafe;

import tech.coffers.veloxsync.core.Record;

import java.util.List;

/**
 * Dead Letter Queue interface for failed records.
 * 
 * <p>
 * Records that fail after all retry attempts are sent to the DLQ
 * for later inspection and manual processing.
 *
 * @author VeloxSync Team
 * @since 1.0.0
 */
public interface DeadLetterQueue {

    /**
     * Adds a failed record to the queue.
     *
     * @param record The failed record
     * @param reason The failure reason
     */
    void add(Record record, String reason);

    /**
     * Returns all records in the DLQ.
     */
    List<DeadLetter> getAll();

    /**
     * Returns the number of records in the DLQ.
     */
    int size();

    /**
     * Clears the DLQ.
     */
    void clear();

    /**
     * A dead letter entry containing the record and failure info.
     */
    record DeadLetter(
            Record record,
            String reason,
            long timestamp) {
    }
}
