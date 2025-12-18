package tech.coffers.veloxsync.server.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import tech.coffers.veloxsync.server.entity.ExecutionEntity;

import java.util.List;

/**
 * Repository for execution/checkpoint state.
 */
@Repository
public interface ExecutionRepository extends JpaRepository<ExecutionEntity, Long> {

    /**
     * Find all executions for a pipeline.
     */
    List<ExecutionEntity> findByPipelineId(Long pipelineId);

    /**
     * Find executions by pipeline and status.
     */
    List<ExecutionEntity> findByPipelineIdAndStatusIn(Long pipelineId, List<String> statuses);

    /**
     * Find all executions for a specific execution run.
     */
    List<ExecutionEntity> findByExecutionId(String executionId);

    /**
     * Find incomplete splits for resume.
     */
    @Query("SELECT e FROM ExecutionEntity e WHERE e.pipelineId = :pipelineId AND e.status IN ('PENDING', 'RUNNING', 'PAUSED', 'FAILED')")
    List<ExecutionEntity> findIncompleteSplits(Long pipelineId);

    /**
     * Update cursor position (for checkpointing).
     */
    @Modifying
    @Query("UPDATE ExecutionEntity e SET e.currentCursor = :cursor, e.processedCount = :count WHERE e.id = :id")
    void updateCursor(Long id, long cursor, long count);

    /**
     * Update status.
     */
    @Modifying
    @Query("UPDATE ExecutionEntity e SET e.status = :status WHERE e.id = :id")
    void updateStatus(Long id, String status);

    /**
     * Calculate total progress for a pipeline execution.
     */
    @Query("SELECT SUM(e.processedCount) FROM ExecutionEntity e WHERE e.executionId = :executionId")
    Long getTotalProcessedCount(String executionId);

    /**
     * Count splits by status for an execution.
     */
    @Query("SELECT COUNT(e) FROM ExecutionEntity e WHERE e.executionId = :executionId AND e.status = :status")
    long countByExecutionIdAndStatus(String executionId, String status);
}
