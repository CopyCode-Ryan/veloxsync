package tech.coffers.veloxsync.server.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tech.coffers.veloxsync.core.SourceSplit;
import tech.coffers.veloxsync.core.Splittable;
import tech.coffers.veloxsync.engine.failsafe.InMemoryDeadLetterQueue;
import tech.coffers.veloxsync.engine.pipeline.Pipeline;
import tech.coffers.veloxsync.engine.pipeline.PipelineBuilder;
import tech.coffers.veloxsync.engine.ratelimit.RateLimiter;
import tech.coffers.veloxsync.plugin.http.HttpSink;
import tech.coffers.veloxsync.plugin.http.HttpSinkConfig;
import tech.coffers.veloxsync.plugin.jdbc.JdbcSource;
import tech.coffers.veloxsync.plugin.jdbc.JdbcSourceConfig;
import tech.coffers.veloxsync.plugin.jdbc.JdbcSourceSplit;
import tech.coffers.veloxsync.server.dto.CreatePipelineRequest;
import tech.coffers.veloxsync.server.dto.PipelineResponse;
import tech.coffers.veloxsync.server.dto.PipelineStatusResponse;
import tech.coffers.veloxsync.server.entity.ExecutionEntity;
import tech.coffers.veloxsync.server.entity.PipelineEntity;
import tech.coffers.veloxsync.server.repository.ExecutionRepository;
import tech.coffers.veloxsync.server.repository.PipelineRepository;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service for managing pipeline lifecycle: create, start, stop, status.
 */
@Service
public class PipelineService {

    private static final Logger log = LoggerFactory.getLogger(PipelineService.class);

    private final PipelineRepository pipelineRepository;
    private final ExecutionRepository executionRepository;
    private final ObjectMapper objectMapper;

    // Active pipelines (in-memory runtime state)
    private final Map<Long, RunningPipeline> runningPipelines = new ConcurrentHashMap<>();

    public PipelineService(PipelineRepository pipelineRepository,
            ExecutionRepository executionRepository,
            ObjectMapper objectMapper) {
        this.pipelineRepository = pipelineRepository;
        this.executionRepository = executionRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * Creates a new pipeline configuration.
     */
    @Transactional
    public PipelineResponse createPipeline(CreatePipelineRequest request) {
        if (pipelineRepository.existsByName(request.name())) {
            throw new IllegalArgumentException("Pipeline with name '" + request.name() + "' already exists");
        }

        PipelineEntity entity = new PipelineEntity();
        entity.setName(request.name());
        entity.setSourceType(request.sourceType() != null ? request.sourceType() : "jdbc");
        entity.setSinkType(request.sinkType() != null ? request.sinkType() : "http");
        entity.setParallelism(request.parallelism() != null ? request.parallelism() : 10);
        entity.setBatchSize(request.batchSize() != null ? request.batchSize() : 500);
        entity.setCronExpression(request.cronExpression());
        entity.setStatus("CREATED");

        try {
            if (request.sourceConfig() != null) {
                entity.setSourceConfig(objectMapper.writeValueAsString(request.sourceConfig()));
            }
            if (request.sinkConfig() != null) {
                entity.setSinkConfig(objectMapper.writeValueAsString(request.sinkConfig()));
            }
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Invalid config JSON", e);
        }

        entity = pipelineRepository.save(entity);
        log.info("Created pipeline: {} (id={})", entity.getName(), entity.getId());

        return PipelineResponse.from(entity);
    }

    /**
     * Starts a pipeline execution asynchronously.
     */
    @Transactional
    public void startPipeline(Long pipelineId) {
        PipelineEntity entity = pipelineRepository.findById(pipelineId)
                .orElseThrow(() -> new IllegalArgumentException("Pipeline not found: " + pipelineId));

        if (runningPipelines.containsKey(pipelineId)) {
            throw new IllegalStateException("Pipeline is already running: " + pipelineId);
        }

        String executionId = UUID.randomUUID().toString().substring(0, 8);
        entity.setStatus("RUNNING");
        pipelineRepository.save(entity);

        // Start in virtual thread
        Thread.startVirtualThread(() -> executePipeline(entity, executionId));

        log.info("Started pipeline: {} (execution={})", entity.getName(), executionId);
    }

    /**
     * Stops a running pipeline gracefully.
     */
    @Transactional
    public void stopPipeline(Long pipelineId) {
        RunningPipeline running = runningPipelines.get(pipelineId);
        if (running == null) {
            throw new IllegalStateException("Pipeline is not running: " + pipelineId);
        }

        running.pipeline.stop();

        PipelineEntity entity = pipelineRepository.findById(pipelineId).orElse(null);
        if (entity != null) {
            entity.setStatus("STOPPED");
            pipelineRepository.save(entity);
        }

        // Mark running splits as PAUSED
        executionRepository.findByExecutionId(running.executionId).stream()
                .filter(e -> "RUNNING".equals(e.getStatus()))
                .forEach(e -> {
                    e.setStatus(ExecutionEntity.STATUS_PAUSED);
                    executionRepository.save(e);
                });

        log.info("Stopped pipeline: {}", pipelineId);
    }

    /**
     * Gets the current status of a pipeline.
     */
    public PipelineStatusResponse getStatus(Long pipelineId) {
        PipelineEntity entity = pipelineRepository.findById(pipelineId)
                .orElseThrow(() -> new IllegalArgumentException("Pipeline not found: " + pipelineId));

        RunningPipeline running = runningPipelines.get(pipelineId);
        if (running == null) {
            return PipelineStatusResponse.notStarted(entity.getId(), entity.getName());
        }

        List<ExecutionEntity> executions = executionRepository.findByExecutionId(running.executionId);
        long totalSplits = executions.size();
        long completedSplits = executions.stream()
                .filter(e -> ExecutionEntity.STATUS_COMPLETED.equals(e.getStatus()))
                .count();
        long processedRecords = executions.stream()
                .mapToLong(ExecutionEntity::getProcessedCount)
                .sum();

        double progressPercent = totalSplits > 0
                ? (completedSplits * 100.0 / totalSplits)
                : 0.0;

        long elapsedMs = Duration.between(running.startedAt, LocalDateTime.now()).toMillis();
        double recordsPerSecond = elapsedMs > 0
                ? (processedRecords * 1000.0 / elapsedMs)
                : 0.0;

        return new PipelineStatusResponse(
                entity.getId(),
                entity.getName(),
                entity.getStatus(),
                running.executionId,
                totalSplits,
                completedSplits,
                processedRecords,
                progressPercent,
                recordsPerSecond,
                running.startedAt,
                elapsedMs);
    }

    /**
     * Lists all pipelines.
     */
    public List<PipelineResponse> listPipelines() {
        return pipelineRepository.findAll().stream()
                .map(PipelineResponse::from)
                .toList();
    }

    /**
     * Deletes a pipeline (must be stopped first).
     */
    @Transactional
    public void deletePipeline(Long pipelineId) {
        if (runningPipelines.containsKey(pipelineId)) {
            throw new IllegalStateException("Cannot delete running pipeline: " + pipelineId);
        }
        pipelineRepository.deleteById(pipelineId);
        log.info("Deleted pipeline: {}", pipelineId);
    }

    /**
     * Executes the pipeline (runs in virtual thread).
     * Supports resume: checks for incomplete splits from previous executions.
     */
    private void executePipeline(PipelineEntity entity, String executionId) {
        try {
            JdbcSourceConfig sourceConfig = parseSourceConfig(entity.getSourceConfig());
            HttpSinkConfig sinkConfig = parseSinkConfig(entity.getSinkConfig());

            JdbcSource source = new JdbcSource();
            HttpSink sink = new HttpSink();

            // Initialize source
            source.init(sourceConfig);

            // Check for incomplete splits from previous execution (RESUME LOGIC)
            List<ExecutionEntity> incompleteSplits = executionRepository.findIncompleteSplits(entity.getId());
            List<JdbcSourceSplit> splits;

            if (!incompleteSplits.isEmpty()) {
                // RESUME: Load splits from checkpoint with current cursor position
                log.info("Resuming pipeline {} with {} incomplete splits", entity.getName(), incompleteSplits.size());
                splits = incompleteSplits.stream()
                        .map(exec -> {
                            JdbcSourceSplit split = new JdbcSourceSplit(
                                    exec.getSplitId(),
                                    sourceConfig.getSplitColumn(),
                                    exec.getStartOffset(),
                                    exec.getEndOffset());
                            // Resume from current cursor, not start offset
                            if (exec.getCurrentCursor() > exec.getStartOffset()) {
                                log.info("Resuming split {} from cursor {} (was {})",
                                        exec.getSplitId(), exec.getCurrentCursor(), exec.getStartOffset());
                                return split.withCursor(exec.getCurrentCursor());
                            }
                            return split;
                        })
                        .toList();

                // Update execution records for this run
                for (ExecutionEntity exec : incompleteSplits) {
                    exec.setExecutionId(executionId);
                    exec.setStatus(ExecutionEntity.STATUS_RUNNING);
                    exec.setStartedAt(LocalDateTime.now());
                    executionRepository.save(exec);
                }
            } else {
                // FRESH START: Calculate new splits
                splits = source.split(entity.getParallelism());

                for (JdbcSourceSplit split : splits) {
                    ExecutionEntity exec = new ExecutionEntity();
                    exec.setPipelineId(entity.getId());
                    exec.setExecutionId(executionId);
                    exec.setSplitId(split.getSplitId());
                    exec.setStartOffset(split.getStart());
                    exec.setEndOffset(split.getEnd());
                    exec.setCurrentCursor(split.getStart());
                    exec.setStatus(ExecutionEntity.STATUS_PENDING);
                    exec.setStartedAt(LocalDateTime.now());
                    executionRepository.save(exec);
                }
            }

            Pipeline pipeline = PipelineBuilder.create(entity.getName())
                    .source(source, sourceConfig)
                    .sink(sink, sinkConfig)
                    .withBatchSize(entity.getBatchSize())
                    .withParallelism(entity.getParallelism())
                    .withRateLimiter(RateLimiter.create(10000))
                    .withDeadLetterQueue(new InMemoryDeadLetterQueue())
                    .build();

            runningPipelines.put(entity.getId(), new RunningPipeline(pipeline, executionId, LocalDateTime.now()));

            // Execute
            Pipeline.PipelineResult result = pipeline.execute();

            // Update status
            entity.setStatus(result.status());
            pipelineRepository.save(entity);

            // Mark all splits as completed
            executionRepository.findByExecutionId(executionId).forEach(exec -> {
                exec.setStatus(ExecutionEntity.STATUS_COMPLETED);
                exec.setFinishedAt(LocalDateTime.now());
                executionRepository.save(exec);
            });

            log.info("Pipeline {} completed: {}", entity.getName(), result.status());

        } catch (Exception e) {
            log.error("Pipeline {} failed: {}", entity.getName(), e.getMessage(), e);
            entity.setStatus("FAILED");
            pipelineRepository.save(entity);
        } finally {
            runningPipelines.remove(entity.getId());
        }
    }

    private JdbcSourceConfig parseSourceConfig(String json) {
        try {
            var dto = objectMapper.readValue(json, CreatePipelineRequest.JdbcSourceConfigDto.class);
            return JdbcSourceConfig.builder()
                    .jdbcUrl(dto.jdbcUrl())
                    .username(dto.username())
                    .password(dto.password())
                    .table(dto.table())
                    .query(dto.query())
                    .splitColumn(dto.splitColumn() != null ? dto.splitColumn() : "id")
                    .fetchSize(dto.fetchSize() != null ? dto.fetchSize() : 1000)
                    .build();
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid source config", e);
        }
    }

    private HttpSinkConfig parseSinkConfig(String json) {
        try {
            var dto = objectMapper.readValue(json, CreatePipelineRequest.HttpSinkConfigDto.class);
            var builder = HttpSinkConfig.builder()
                    .endpoint(dto.endpoint())
                    .method(dto.method() != null ? dto.method() : "POST");
            if (dto.headers() != null) {
                dto.headers().forEach(builder::header);
            }
            if (dto.timeoutSeconds() != null) {
                builder.timeoutMs(dto.timeoutSeconds() * 1000);
            }
            return builder.build();
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid sink config", e);
        }
    }

    /**
     * Holds runtime state for a running pipeline.
     */
    private record RunningPipeline(Pipeline pipeline, String executionId, LocalDateTime startedAt) {
    }
}
