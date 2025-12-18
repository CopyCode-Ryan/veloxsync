package tech.coffers.veloxsync.server.dto;

/**
 * Request DTO for creating a new pipeline.
 */
public record CreatePipelineRequest(
        String name,
        String sourceType,
        JdbcSourceConfigDto sourceConfig,
        String sinkType,
        HttpSinkConfigDto sinkConfig,
        Integer parallelism,
        Integer batchSize,
        String cronExpression) {
    /**
     * JDBC source configuration.
     */
    public record JdbcSourceConfigDto(
            String jdbcUrl,
            String username,
            String password,
            String table,
            String query,
            String splitColumn,
            Integer fetchSize) {
    }

    /**
     * HTTP sink configuration.
     */
    public record HttpSinkConfigDto(
            String endpoint,
            String method,
            java.util.Map<String, String> headers,
            Integer timeoutSeconds,
            Integer maxRetries) {
    }
}
