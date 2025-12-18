package tech.coffers.veloxsync.core;

/**
 * Represents a split/partition of a data source for parallel processing.
 * 
 * <p>
 * Each split defines a subset of data that can be read independently
 * by a separate virtual thread.
 *
 * @author VeloxSync Team
 * @since 1.0.0
 */
public interface SourceSplit {

    /**
     * Returns the unique identifier for this split.
     */
    String getSplitId();

    /**
     * Returns the start position (inclusive) for range-based splits.
     */
    long getStart();

    /**
     * Returns the end position (exclusive) for range-based splits.
     */
    long getEnd();
}
