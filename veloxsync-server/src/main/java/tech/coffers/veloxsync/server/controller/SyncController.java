package tech.coffers.veloxsync.server.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tech.coffers.veloxsync.server.dto.CreatePipelineRequest;
import tech.coffers.veloxsync.server.dto.PipelineResponse;
import tech.coffers.veloxsync.server.dto.PipelineStatusResponse;
import tech.coffers.veloxsync.server.service.PipelineService;

import java.util.List;
import java.util.Map;

/**
 * REST API controller for VeloxSync pipeline management.
 */
@RestController
@RequestMapping("/api")
public class SyncController {

    private final PipelineService pipelineService;

    public SyncController(PipelineService pipelineService) {
        this.pipelineService = pipelineService;
    }

    // ==================== Health & Info ====================

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "veloxsync"));
    }

    @GetMapping("/info")
    public ResponseEntity<Map<String, Object>> info() {
        return ResponseEntity.ok(Map.of(
                "name", "VeloxSync",
                "version", "1.0.0-SNAPSHOT",
                "description", "High-performance data synchronization engine"));
    }

    // ==================== Pipeline CRUD ====================

    /**
     * Create a new pipeline.
     * 
     * POST /api/pipelines
     */
    @PostMapping("/pipelines")
    public ResponseEntity<PipelineResponse> createPipeline(@RequestBody CreatePipelineRequest request) {
        PipelineResponse response = pipelineService.createPipeline(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * List all pipelines.
     * 
     * GET /api/pipelines
     */
    @GetMapping("/pipelines")
    public ResponseEntity<List<PipelineResponse>> listPipelines() {
        return ResponseEntity.ok(pipelineService.listPipelines());
    }

    /**
     * Get pipeline status and progress.
     * 
     * GET /api/pipelines/{id}/status
     */
    @GetMapping("/pipelines/{id}/status")
    public ResponseEntity<PipelineStatusResponse> getPipelineStatus(@PathVariable Long id) {
        return ResponseEntity.ok(pipelineService.getStatus(id));
    }

    // ==================== Pipeline Control ====================

    /**
     * Start a pipeline execution.
     * 
     * POST /api/pipelines/{id}/start
     */
    @PostMapping("/pipelines/{id}/start")
    public ResponseEntity<Map<String, String>> startPipeline(@PathVariable Long id) {
        pipelineService.startPipeline(id);
        return ResponseEntity.ok(Map.of(
                "message", "Pipeline started",
                "pipelineId", String.valueOf(id)));
    }

    /**
     * Stop a running pipeline.
     * 
     * POST /api/pipelines/{id}/stop
     */
    @PostMapping("/pipelines/{id}/stop")
    public ResponseEntity<Map<String, String>> stopPipeline(@PathVariable Long id) {
        pipelineService.stopPipeline(id);
        return ResponseEntity.ok(Map.of(
                "message", "Pipeline stopped",
                "pipelineId", String.valueOf(id)));
    }

    /**
     * Delete a pipeline (must be stopped first).
     * 
     * DELETE /api/pipelines/{id}
     */
    @DeleteMapping("/pipelines/{id}")
    public ResponseEntity<Void> deletePipeline(@PathVariable Long id) {
        pipelineService.deletePipeline(id);
        return ResponseEntity.noContent().build();
    }

    // ==================== Exception Handling ====================

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleIllegalArgument(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> handleIllegalState(IllegalStateException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", e.getMessage()));
    }
}
