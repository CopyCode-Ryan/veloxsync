package tech.coffers.veloxsync.plugin.jdbc;

import tech.coffers.veloxsync.core.SourceSplit;

/**
 * JDBC source split based on numeric primary key ranges.
 * 
 * <p>
 * Each split represents a range: {@code id >= start AND id < end}
 *
 * @author VeloxSync Team
 * @since 1.0.0
 */
public class JdbcSourceSplit implements SourceSplit {

    private final String splitId;
    private final long start;
    private final long end;
    private final String splitColumn;

    public JdbcSourceSplit(String splitId, String splitColumn, long start, long end) {
        this.splitId = splitId;
        this.splitColumn = splitColumn;
        this.start = start;
        this.end = end;
    }

    @Override
    public String getSplitId() {
        return splitId;
    }

    @Override
    public long getStart() {
        return start;
    }

    @Override
    public long getEnd() {
        return end;
    }

    public String getSplitColumn() {
        return splitColumn;
    }

    /**
     * Generates the WHERE clause for this split.
     * 
     * @return SQL condition like "id >= 0 AND id < 10000"
     */
    public String toWhereClause() {
        return String.format("%s >= %d AND %s < %d", splitColumn, start, splitColumn, end);
    }

    /**
     * Returns the number of records this split is estimated to contain.
     */
    public long estimatedSize() {
        return end - start;
    }

    /**
     * Creates a new split starting from the given cursor position.
     * Used for resuming from a checkpoint.
     *
     * @param cursor The position to resume from
     * @return A new split with updated start position
     */
    public JdbcSourceSplit withCursor(long cursor) {
        return new JdbcSourceSplit(splitId, splitColumn, cursor, end);
    }

    @Override
    public String toString() {
        return String.format("JdbcSourceSplit[%s: %s in [%d, %d)]", splitId, splitColumn, start, end);
    }
}
