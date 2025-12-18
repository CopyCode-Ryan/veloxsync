package tech.coffers.veloxsync.engine.pipeline;

import tech.coffers.veloxsync.core.Record;
import tech.coffers.veloxsync.core.Sink;
import tech.coffers.veloxsync.core.Source;

/**
 * Pipeline interface for orchestrating data synchronization.
 * 
 * <p>
 * A Pipeline connects a Source to a Sink and manages the flow of records
 * through optional transformation stages.
 *
 * @author VeloxSync Team
 * @since 1.0.0
 */
public interface Pipeline extends AutoCloseable {

    /**
     * Starts the pipeline execution.
     *
     * @return PipelineResult with execution statistics
     */
    PipelineResult execute();

    /**
     * Stops the pipeline gracefully.
     */
    void stop();

    /**
     * Returns whether the pipeline is currently running.
     */
    boolean isRunning();

    /**
     * Returns the pipeline name.
     */
    String getName();

    /**
     * Result of pipeline execution.
     */
    record PipelineResult(
            long totalRecords,
            long successCount,
            long failureCount,
            long durationMs,
            String status) {
        public double recordsPerSecond() {
            return durationMs > 0 ? (totalRecords * 1000.0) / durationMs : 0;
        }

        public boolean isSuccess() {
            return failureCount == 0 && "COMPLETED".equals(status);
        }
    }
}
