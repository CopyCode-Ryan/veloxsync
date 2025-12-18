package tech.coffers.veloxsync.plugin.jdbc;

import tech.coffers.veloxsync.core.SourceConfig;

import java.util.Objects;

/**
 * Configuration for JDBC data source.
 * 
 * @author VeloxSync Team
 * @since 1.0.0
 */
public class JdbcSourceConfig implements SourceConfig {

    private final String jdbcUrl;
    private final String username;
    private final String password;
    private final String table;
    private final String query;
    private final String splitColumn; // Column for sharding (e.g., "id")
    private final int fetchSize;
    private final int batchSize;

    private JdbcSourceConfig(Builder builder) {
        this.jdbcUrl = builder.jdbcUrl;
        this.username = builder.username;
        this.password = builder.password;
        this.table = builder.table;
        this.query = builder.query;
        this.splitColumn = builder.splitColumn;
        this.fetchSize = builder.fetchSize;
        this.batchSize = builder.batchSize;
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public void validate() {
        if (jdbcUrl == null || jdbcUrl.isBlank()) {
            throw new IllegalArgumentException("JDBC URL is required");
        }
        if ((table == null || table.isBlank()) && (query == null || query.isBlank())) {
            throw new IllegalArgumentException("Either table or query is required");
        }
    }

    @Override
    public int getBatchSize() {
        return batchSize;
    }

    public String getJdbcUrl() {
        return jdbcUrl;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public String getTable() {
        return table;
    }

    public String getQuery() {
        return query;
    }

    public String getSplitColumn() {
        return splitColumn;
    }

    public int getFetchSize() {
        return fetchSize;
    }

    public String getEffectiveQuery() {
        if (query != null && !query.isBlank()) {
            return query;
        }
        return "SELECT * FROM " + table;
    }

    public static class Builder {
        private String jdbcUrl;
        private String username;
        private String password;
        private String table;
        private String query;
        private String splitColumn = "id"; // Default split column
        private int fetchSize = 1000;
        private int batchSize = 1000;

        public Builder jdbcUrl(String jdbcUrl) {
            this.jdbcUrl = jdbcUrl;
            return this;
        }

        public Builder username(String username) {
            this.username = username;
            return this;
        }

        public Builder password(String password) {
            this.password = password;
            return this;
        }

        public Builder table(String table) {
            this.table = table;
            return this;
        }

        public Builder query(String query) {
            this.query = query;
            return this;
        }

        public Builder splitColumn(String splitColumn) {
            this.splitColumn = splitColumn;
            return this;
        }

        public Builder fetchSize(int fetchSize) {
            this.fetchSize = fetchSize;
            return this;
        }

        public Builder batchSize(int batchSize) {
            this.batchSize = batchSize;
            return this;
        }

        public JdbcSourceConfig build() {
            JdbcSourceConfig config = new JdbcSourceConfig(this);
            config.validate();
            return config;
        }
    }
}
