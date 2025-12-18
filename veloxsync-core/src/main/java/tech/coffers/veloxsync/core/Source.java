package tech.coffers.veloxsync.core;

import java.util.Iterator;
import java.util.stream.Stream;

/**
 * Data source interface for reading records.
 * 
 * <p>
 * Implementations of this interface are responsible for:
 * <ul>
 * <li>Connecting to the data source</li>
 * <li>Reading records in a streaming fashion to avoid OOM</li>
 * <li>Properly closing resources when done</li>
 * </ul>
 *
 * <p>
 * Sources should be designed for use with virtual threads,
 * avoiding blocking operations where possible or using appropriate
 * carriers for blocking I/O.
 *
 * @param <C> The configuration type for this source
 * @author VeloxSync Team
 * @since 1.0.0
 */
public interface Source<C extends SourceConfig> extends AutoCloseable {

    /**
     * Initializes the source with the given configuration.
     *
     * @param config The source configuration
     * @throws SourceException if initialization fails
     */
    void init(C config) throws SourceException;

    /**
     * Reads records as a stream for lazy evaluation.
     * 
     * <p>
     * This method supports backpressure by returning a Stream
     * that only fetches records as they are consumed.
     *
     * @return A stream of records
     * @throws SourceException if reading fails
     */
    Stream<Record> read() throws SourceException;

    /**
     * Reads records as an iterator for pull-based consumption.
     *
     * @return An iterator over records
     * @throws SourceException if reading fails
     */
    default Iterator<Record> readIterator() throws SourceException {
        return read().iterator();
    }

    /**
     * Returns the name of this source type.
     */
    String getSourceType();

    /**
     * Closes the source and releases any resources.
     */
    @Override
    void close();
}
