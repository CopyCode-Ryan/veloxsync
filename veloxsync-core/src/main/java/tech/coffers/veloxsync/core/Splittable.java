package tech.coffers.veloxsync.core;

import java.util.List;

/**
 * Interface for data sources that support parallel split reading.
 * 
 * <p>
 * A Splittable source can divide its data into multiple partitions
 * that can be read concurrently by virtual threads, significantly
 * improving throughput for large datasets.
 *
 * <p>
 * Example: A JDBC source with 30 million rows can be split into
 * 20 partitions of 1.5 million rows each, enabling parallel reads.
 *
 * @param <S> The type of split produced by this source
 * @author VeloxSync Team
 * @since 1.0.0
 */
public interface Splittable<S extends SourceSplit> {

    /**
     * Splits the source into multiple partitions for parallel processing.
     *
     * @param parallelism The desired number of parallel readers
     * @return A list of splits, each defining a partition of the data
     */
    List<S> split(int parallelism);

    /**
     * Checks if this source supports splitting.
     * 
     * <p>
     * Some sources may not support splitting due to their nature
     * (e.g., streaming sources, or sources without a splittable key).
     *
     * @return true if the source can be split
     */
    default boolean isSplittable() {
        return true;
    }
}
