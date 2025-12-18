package tech.coffers.veloxsync.server.dto;

import java.time.LocalDateTime;

/**
 * Response DTO for pipeline status queries.
 */
public record PipelineStatusResponse(
        Long id,
        String name,
        String status,
        String executionId,
        long totalSplits,
        long completedSplits,
        long processedRecords,
        double progressPercent,
        double recordsPerSecond,
        LocalDateTime startedAt,
        Long elapsedMs) {
    public static PipelineStatusResponse notStarted(Long id, String name) {
        return new PipelineStatusResponse(
                id, name, "CREATED", null, 0, 0, 0, 0.0, 0.0, null, null);
    }
}
