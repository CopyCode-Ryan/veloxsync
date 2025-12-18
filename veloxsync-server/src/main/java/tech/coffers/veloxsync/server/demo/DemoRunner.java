package tech.coffers.veloxsync.server.demo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tech.coffers.veloxsync.core.Record;
import tech.coffers.veloxsync.core.Sink;
import tech.coffers.veloxsync.core.SinkConfig;
import tech.coffers.veloxsync.core.SinkException;
import tech.coffers.veloxsync.engine.failsafe.InMemoryDeadLetterQueue;
import tech.coffers.veloxsync.engine.pipeline.Pipeline;
import tech.coffers.veloxsync.engine.pipeline.PipelineBuilder;
import tech.coffers.veloxsync.engine.ratelimit.RateLimiter;
import tech.coffers.veloxsync.plugin.jdbc.JdbcSource;
import tech.coffers.veloxsync.plugin.jdbc.JdbcSourceConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Demo runner for end-to-end pipeline testing.
 * 
 * <p>
 * This runner:
 * <ul>
 * <li>Creates an H2 in-memory database with 100,000 records</li>
 * <li>Uses a mock HTTP sink that counts processed records</li>
 * <li>Executes the pipeline with parallel sharding</li>
 * <li>Validates the total processed count</li>
 * </ul>
 *
 * <p>
 * Run with: {@code --spring.profiles.active=demo}
 *
 * @author VeloxSync Team
 * @since 1.0.0
 */
@Component
@Profile("demo")
public class DemoRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoRunner.class);

    private static final int TOTAL_RECORDS = 100_000;
    private static final int PARALLELISM = 10;
    private static final int BATCH_SIZE = 500;

    @Override
    public void run(String... args) throws Exception {
        log.info("=".repeat(60));
        log.info("VeloxSync Demo: End-to-End Pipeline Test");
        log.info("=".repeat(60));

        // Step 1: Create H2 database and populate with test data
        String jdbcUrl = "jdbc:h2:mem:veloxsync_demo;DB_CLOSE_DELAY=-1";
        setupDatabase(jdbcUrl);

        // Step 2: Create mock sink to count processed records
        MockHttpSink mockSink = new MockHttpSink();

        // Step 3: Configure and build the pipeline
        JdbcSource jdbcSource = new JdbcSource();
        JdbcSourceConfig sourceConfig = JdbcSourceConfig.builder()
                .jdbcUrl(jdbcUrl)
                .username("sa")
                .password("")
                .table("source_table")
                .splitColumn("id")
                .fetchSize(1000)
                .build();

        MockSinkConfig sinkConfig = new MockSinkConfig();

        Pipeline pipeline = PipelineBuilder.create("demo-pipeline")
                .source(jdbcSource, sourceConfig)
                .sink(mockSink, sinkConfig)
                .withBatchSize(BATCH_SIZE)
                .withParallelism(PARALLELISM)
                .withRateLimiter(RateLimiter.create(50000)) // 50k/sec limit
                .withDeadLetterQueue(new InMemoryDeadLetterQueue())
                .build();

        // Step 4: Execute the pipeline
        log.info("Starting pipeline with {} parallelism, batch size {}", PARALLELISM, BATCH_SIZE);
        Pipeline.PipelineResult result = pipeline.execute();

        // Step 5: Validate results
        log.info("=".repeat(60));
        log.info("Pipeline Result:");
        log.info("  Status: {}", result.status());
        log.info("  Total Records: {}", result.totalRecords());
        log.info("  Success Count: {}", result.successCount());
        log.info("  Failure Count: {}", result.failureCount());
        log.info("  Duration: {} ms", result.durationMs());
        log.info("  Throughput: {:.1f} records/sec", result.recordsPerSecond());
        log.info("=".repeat(60));

        // Validation
        long mockProcessed = mockSink.getProcessedCount();
        log.info("Mock Sink Processed: {}", mockProcessed);

        if (mockProcessed == TOTAL_RECORDS) {
            log.info("✅ SUCCESS: Total Processed: {}", mockProcessed);
        } else {
            log.error("❌ FAILED: Expected {}, got {}", TOTAL_RECORDS, mockProcessed);
        }

        // Cleanup
        pipeline.close();
        log.info("Demo completed.");
    }

    private void setupDatabase(String jdbcUrl) throws Exception {
        log.info("Setting up H2 database with {} records...", TOTAL_RECORDS);

        try (Connection conn = DriverManager.getConnection(jdbcUrl, "sa", "");
                Statement stmt = conn.createStatement()) {

            // Create table
            stmt.execute("""
                        CREATE TABLE source_table (
                            id BIGINT PRIMARY KEY,
                            name VARCHAR(100),
                            email VARCHAR(200),
                            created_at TIMESTAMP
                        )
                    """);

            // Insert records in batches for better performance
            conn.setAutoCommit(false);
            int batchSize = 10000;

            for (int i = 0; i < TOTAL_RECORDS; i++) {
                stmt.addBatch(String.format(
                        "INSERT INTO source_table (id, name, email, created_at) VALUES (%d, 'User_%d', 'user%d@example.com', CURRENT_TIMESTAMP())",
                        i, i, i));

                if ((i + 1) % batchSize == 0) {
                    stmt.executeBatch();
                    conn.commit();
                    log.info("  Inserted {} records...", i + 1);
                }
            }

            // Execute remaining
            stmt.executeBatch();
            conn.commit();
        }

        log.info("Database setup complete with {} records", TOTAL_RECORDS);
    }

    /**
     * Mock HTTP sink that counts processed records.
     */
    static class MockHttpSink implements Sink<MockSinkConfig> {

        private final AtomicLong processedCount = new AtomicLong(0);

        @Override
        public void init(MockSinkConfig config) {
            // No-op
        }

        @Override
        public void write(Record record) {
            processedCount.incrementAndGet();
        }

        @Override
        public WriteResult writeBatch(List<Record> records) {
            processedCount.addAndGet(records.size());
            return WriteResult.success(records.size());
        }

        @Override
        public void flush() {
            // No-op
        }

        @Override
        public String getSinkType() {
            return "mock-http";
        }

        @Override
        public void close() {
            // No-op
        }

        public long getProcessedCount() {
            return processedCount.get();
        }
    }

    /**
     * Mock sink configuration.
     */
    static class MockSinkConfig implements SinkConfig {
        @Override
        public void validate() {
            // Always valid
        }
    }
}
