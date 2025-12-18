package tech.coffers.veloxsync.server.dto;

import tech.coffers.veloxsync.server.entity.PipelineEntity;

import java.time.LocalDateTime;

/**
 * Response DTO for pipeline details.
 */
public record PipelineResponse(
        Long id,
        String name,
        String sourceType,
        String sinkType,
        int parallelism,
        int batchSize,
        String status,
        LocalDateTime createdAt) {
    public static PipelineResponse from(PipelineEntity entity) {
        return new PipelineResponse(
                entity.getId(),
                entity.getName(),
                entity.getSourceType(),
                entity.getSinkType(),
                entity.getParallelism(),
                entity.getBatchSize(),
                entity.getStatus(),
                entity.getCreatedAt());
    }
}
