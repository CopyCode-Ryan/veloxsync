package tech.coffers.veloxsync.plugin.jdbc;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tech.coffers.veloxsync.core.Record;
import tech.coffers.veloxsync.core.Source;
import tech.coffers.veloxsync.core.SourceException;
import tech.coffers.veloxsync.core.Splittable;

import java.sql.*;
import java.util.*;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * JDBC-based data source implementation with smart sharding support.
 * 
 * <p>
 * Features:
 * <ul>
 * <li>Connection pooling via HikariCP</li>
 * <li>Streaming results to prevent OOM</li>
 * <li>Configurable fetch size</li>
 * <li>Smart sharding based on numeric primary key</li>
 * </ul>
 *
 * @author VeloxSync Team
 * @since 1.0.0
 */
public class JdbcSource implements Source<JdbcSourceConfig>, Splittable<JdbcSourceSplit> {

    private static final Logger log = LoggerFactory.getLogger(JdbcSource.class);

    private JdbcSourceConfig config;
    private HikariDataSource dataSource;
    private JdbcSourceSplit currentSplit; // For split-based reading

    @Override
    public void init(JdbcSourceConfig config) throws SourceException {
        this.config = config;
        config.validate();

        try {
            HikariConfig hikariConfig = new HikariConfig();
            hikariConfig.setJdbcUrl(config.getJdbcUrl());
            hikariConfig.setUsername(config.getUsername());
            hikariConfig.setPassword(config.getPassword());
            hikariConfig.setMaximumPoolSize(20); // Increased for parallel splits
            hikariConfig.setMinimumIdle(2);
            hikariConfig.setPoolName("veloxsync-jdbc-source");

            this.dataSource = new HikariDataSource(hikariConfig);
            log.info("JDBC source initialized: {}", config.getJdbcUrl());
        } catch (Exception e) {
            throw new SourceException("Failed to initialize JDBC source", e);
        }
    }

    /**
     * Splits the source data into multiple partitions for parallel reading.
     * 
     * <p>
     * This method queries MIN/MAX of the split column and divides the range
     * into equal partitions.
     *
     * @param parallelism Number of parallel readers
     * @return List of JdbcSourceSplit representing data partitions
     */
    @Override
    public List<JdbcSourceSplit> split(int parallelism) {
        if (config == null) {
            throw new IllegalStateException("Source must be initialized before splitting");
        }

        String splitColumn = config.getSplitColumn();
        String table = config.getTable();

        if (table == null || table.isBlank()) {
            log.warn("Cannot split custom query, returning single split");
            return List.of(new JdbcSourceSplit("split-0", splitColumn, Long.MIN_VALUE, Long.MAX_VALUE));
        }

        try (Connection conn = dataSource.getConnection();
                Statement stmt = conn.createStatement()) {

            // Query MIN and MAX of split column
            String minMaxQuery = String.format(
                    "SELECT MIN(%s) as min_val, MAX(%s) as max_val FROM %s",
                    splitColumn, splitColumn, table);

            log.info("Querying split range: {}", minMaxQuery);
            ResultSet rs = stmt.executeQuery(minMaxQuery);

            if (!rs.next()) {
                log.warn("Table is empty, returning empty split list");
                return List.of();
            }

            long minVal = rs.getLong("min_val");
            long maxVal = rs.getLong("max_val");
            rs.close();

            if (minVal == maxVal) {
                log.info("Single value in table, returning single split");
                return List.of(new JdbcSourceSplit("split-0", splitColumn, minVal, maxVal + 1));
            }

            // Calculate step size
            long range = maxVal - minVal + 1;
            long step = Math.max(1, range / parallelism);

            List<JdbcSourceSplit> splits = new ArrayList<>();
            long start = minVal;

            for (int i = 0; i < parallelism && start <= maxVal; i++) {
                long end = (i == parallelism - 1) ? maxVal + 1 : Math.min(start + step, maxVal + 1);
                splits.add(new JdbcSourceSplit("split-" + i, splitColumn, start, end));
                log.info("Created split-{}: {} in [{}, {})", i, splitColumn, start, end);
                start = end;
            }

            log.info("Split table {} into {} partitions (range: {} to {})",
                    table, splits.size(), minVal, maxVal);

            return splits;

        } catch (SQLException e) {
            throw new SourceException("Failed to calculate splits", e);
        }
    }

    /**
     * Creates a new JdbcSource instance configured to read a specific split.
     *
     * @param split The split to read
     * @return A new JdbcSource configured for the split
     */
    public JdbcSource forSplit(JdbcSourceSplit split) {
        JdbcSource splitSource = new JdbcSource();
        splitSource.config = this.config;
        splitSource.dataSource = this.dataSource; // Share connection pool
        splitSource.currentSplit = split;
        return splitSource;
    }

    @Override
    public Stream<Record> read() throws SourceException {
        try {
            Connection connection = dataSource.getConnection();
            Statement statement = connection.createStatement(
                    ResultSet.TYPE_FORWARD_ONLY,
                    ResultSet.CONCUR_READ_ONLY);
            statement.setFetchSize(config.getFetchSize());

            String query = buildQuery();
            log.info("Executing query: {}", query);

            ResultSet resultSet = statement.executeQuery(query);
            ResultSetMetaData metaData = resultSet.getMetaData();
            int columnCount = metaData.getColumnCount();
            List<String> columnNames = new ArrayList<>(columnCount);
            for (int i = 1; i <= columnCount; i++) {
                columnNames.add(metaData.getColumnName(i));
            }

            Iterator<Record> iterator = new Iterator<>() {
                private boolean hasNext;
                private boolean checked = false;

                @Override
                public boolean hasNext() {
                    if (!checked) {
                        try {
                            hasNext = resultSet.next();
                            checked = true;
                            if (!hasNext) {
                                closeResources(resultSet, statement, connection);
                            }
                        } catch (SQLException e) {
                            throw new SourceException("Error reading result set", e);
                        }
                    }
                    return hasNext;
                }

                @Override
                public Record next() {
                    if (!hasNext()) {
                        throw new NoSuchElementException();
                    }
                    checked = false;
                    try {
                        return mapRow(resultSet, columnNames);
                    } catch (SQLException e) {
                        throw new SourceException("Error mapping row", e);
                    }
                }
            };

            Spliterator<Record> spliterator = Spliterators.spliteratorUnknownSize(
                    iterator, Spliterator.ORDERED | Spliterator.NONNULL);

            return StreamSupport.stream(spliterator, false)
                    .onClose(() -> closeResources(resultSet, statement, connection));

        } catch (SQLException e) {
            throw new SourceException("Failed to execute query", e);
        }
    }

    /**
     * Builds the query, adding WHERE clause for split if applicable.
     */
    private String buildQuery() {
        String baseQuery = config.getEffectiveQuery();

        if (currentSplit == null) {
            return baseQuery;
        }

        // Add split WHERE clause
        String whereClause = currentSplit.toWhereClause();

        // Check if base query already has WHERE
        String upperQuery = baseQuery.toUpperCase();
        if (upperQuery.contains(" WHERE ")) {
            return baseQuery + " AND " + whereClause;
        } else if (upperQuery.contains(" ORDER BY ")) {
            int orderByIndex = upperQuery.indexOf(" ORDER BY ");
            return baseQuery.substring(0, orderByIndex) + " WHERE " + whereClause + baseQuery.substring(orderByIndex);
        } else {
            return baseQuery + " WHERE " + whereClause;
        }
    }

    private Record mapRow(ResultSet rs, List<String> columnNames) throws SQLException {
        Map<String, Object> data = new LinkedHashMap<>();
        String key = null;

        for (int i = 0; i < columnNames.size(); i++) {
            String columnName = columnNames.get(i);
            Object value = rs.getObject(i + 1);
            data.put(columnName, value);

            // Use first column as key if not set
            if (key == null && value != null) {
                key = String.valueOf(value);
            }
        }

        if (key == null) {
            key = UUID.randomUUID().toString();
        }

        return Record.of(key, data);
    }

    private void closeResources(ResultSet rs, Statement stmt, Connection conn) {
        try {
            if (rs != null)
                rs.close();
            if (stmt != null)
                stmt.close();
            if (conn != null)
                conn.close();
        } catch (SQLException e) {
            log.warn("Error closing JDBC resources", e);
        }
    }

    @Override
    public String getSourceType() {
        return "jdbc";
    }

    @Override
    public void close() {
        // Only close dataSource if this is the main source (not a split)
        if (currentSplit == null && dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            log.info("JDBC source closed");
        }
    }

    /**
     * Returns the current split being read, or null if reading entire source.
     */
    public JdbcSourceSplit getCurrentSplit() {
        return currentSplit;
    }
}
