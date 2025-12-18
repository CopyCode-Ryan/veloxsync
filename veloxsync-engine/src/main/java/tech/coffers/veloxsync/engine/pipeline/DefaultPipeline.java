package tech.coffers.veloxsync.engine.pipeline;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tech.coffers.veloxsync.core.Record;
import tech.coffers.veloxsync.core.Sink;
import tech.coffers.veloxsync.core.SinkConfig;
import tech.coffers.veloxsync.core.Source;
import tech.coffers.veloxsync.core.SourceConfig;
import tech.coffers.veloxsync.core.SourceSplit;
import tech.coffers.veloxsync.core.Splittable;
import tech.coffers.veloxsync.engine.backpressure.BackpressureQueue;
import tech.coffers.veloxsync.engine.batch.BatchAccumulator;
import tech.coffers.veloxsync.engine.concurrent.VirtualThreadExecutor;
import tech.coffers.veloxsync.engine.failsafe.DeadLetterQueue;
import tech.coffers.veloxsync.engine.failsafe.RetryPolicy;
import tech.coffers.veloxsync.engine.ratelimit.RateLimiter;

import java.lang.reflect.Method;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;

/**
 * Default implementation of the Pipeline interface using Virtual Threads.
 * 
 * <p>
 * This implementation leverages Java 21 Virtual Threads for high concurrency
 * with low memory footprint. Features include:
 * <ul>
 * <li>Parallel split reading for large datasets</li>
 * <li>Backpressure via bounded blocking queues</li>
 * <li>Batch accumulation with size and time thresholds</li>
 * <li>Rate limiting to prevent overwhelming sinks</li>
 * <li>Retry with exponential backoff</li>
 * <li>Dead letter queue for failed records</li>
 * </ul>
 *
 * @author VeloxSync Team
 * @since 1.0.0
 */
@SuppressWarnings({ "unchecked", "rawtypes" })
public class DefaultPipeline implements Pipeline {

    private static final Logger log = LoggerFactory.getLogger(DefaultPipeline.class);

    private final String name;
    private final Source source;
    private final SourceConfig sourceConfig;
    private final Sink sink;
    private final SinkConfig sinkConfig;
    private final Function<Record, Record> transformer;
    private final RateLimiter rateLimiter;
    private final RetryPolicy retryPolicy;
    private final DeadLetterQueue deadLetterQueue;
    private final int batchSize;
    private final int parallelism;
    private final Duration batchMaxWait;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicLong successCount = new AtomicLong(0);
    private final AtomicLong failureCount = new AtomicLong(0);
    private final AtomicInteger activeProducers = new AtomicInteger(0);

    private VirtualThreadExecutor executor;
    private BackpressureQueue<Record> queue;

    DefaultPipeline(PipelineBuilder builder) {
        this.name = builder.getName();
        this.source = builder.getSource();
        this.sourceConfig = builder.getSourceConfig();
        this.sink = builder.getSink();
        this.sinkConfig = builder.getSinkConfig();
        this.transformer = builder.getTransformer();
        this.rateLimiter = builder.getRateLimiter();
        this.retryPolicy = builder.getRetryPolicy();
        this.deadLetterQueue = builder.getDeadLetterQueue();
        this.batchSize = builder.getBatchSize();
        this.parallelism = builder.getParallelism();
        this.batchMaxWait = Duration.ofMillis(200);
    }

    @Override
    public PipelineResult execute() {
        if (!running.compareAndSet(false, true)) {
            throw new IllegalStateException("Pipeline is already running");
        }

        log.info("Starting pipeline: {}", name);
        long startTime = System.currentTimeMillis();

        try {
            // Initialize components
            source.init(sourceConfig);
            sink.init(sinkConfig);

            executor = VirtualThreadExecutor.create(name + "-executor", parallelism * 2);
            queue = new BackpressureQueue<>(batchSize * 10);

            // Check if source supports splitting
            if (source instanceof Splittable<?> splittable && splittable.isSplittable()) {
                startParallelReading(splittable);
            } else {
                executor.submit(this::produceRecords);
            }

            // Start consumers with batch accumulator
            for (int i = 0; i < parallelism; i++) {
                final int consumerId = i;
                executor.submit(() -> consumeRecordsWithBatch(consumerId));
            }

            // Wait for completion
            executor.awaitCompletion();

            long duration = System.currentTimeMillis() - startTime;
            long total = successCount.get() + failureCount.get();

            double throughput = duration > 0 ? (total * 1000.0 / duration) : 0;
            log.info("Pipeline {} completed: {} records in {}ms ({} records/sec)",
                    name, total, duration, String.format("%.1f", throughput));

            return new PipelineResult(
                    total,
                    successCount.get(),
                    failureCount.get(),
                    duration,
                    failureCount.get() == 0 ? "COMPLETED" : "COMPLETED_WITH_ERRORS");
        } catch (Exception e) {
            log.error("Pipeline {} failed: {}", name, e.getMessage(), e);
            long duration = System.currentTimeMillis() - startTime;
            return new PipelineResult(
                    successCount.get() + failureCount.get(),
                    successCount.get(),
                    failureCount.get(),
                    duration,
                    "FAILED");
        } finally {
            running.set(false);
            cleanup();
        }
    }

    /**
     * Starts parallel reading using splits.
     */
    private void startParallelReading(Splittable<?> splittable) {
        List<? extends SourceSplit> splits = splittable.split(parallelism);
        log.info("Source split into {} partitions for parallel reading", splits.size());

        activeProducers.set(splits.size());
        for (SourceSplit split : splits) {
            executor.submit(() -> produceRecordsFromSplit(split));
        }
    }

    /**
     * Produces records from a specific split using reflection to avoid plugin
     * dependency.
     */
    private void produceRecordsFromSplit(SourceSplit split) {
        try {
            log.info("[{}] Starting to read range [{}, {})",
                    split.getSplitId(), split.getStart(), split.getEnd());

            // Use reflection to call forSplit if available
            Source splitSource = source;
            try {
                Method forSplitMethod = source.getClass().getMethod("forSplit", split.getClass());
                splitSource = (Source) forSplitMethod.invoke(source, split);
            } catch (NoSuchMethodException e) {
                log.debug("Source doesn't support forSplit, using full source");
            }

            long count = 0;
            var stream = splitSource.read();
            var iterator = stream.iterator();

            while (iterator.hasNext() && running.get()) {
                Object obj = iterator.next();
                Record record = (Record) obj;
                Record transformed = transformer != null ? transformer.apply(record) : record;
                queue.put(transformed);
                count++;

                if (count % 10000 == 0) {
                    log.debug("[{}] Read {} records", split.getSplitId(), count);
                }
            }

            log.info("[{}] Completed reading {} records", split.getSplitId(), count);

        } catch (Exception e) {
            log.error("[{}] Error reading split: {}", split.getSplitId(), e.getMessage(), e);
        } finally {
            // When all producers finish, mark queue complete
            if (activeProducers.decrementAndGet() == 0) {
                log.info("All split readers completed, marking queue complete");
                queue.markComplete();
            }
        }
    }

    /**
     * Single-threaded record production (fallback for non-splittable sources).
     */
    private void produceRecords() {
        try {
            source.read().forEach(obj -> {
                if (!running.get())
                    return;

                Record record = (Record) obj;
                Record transformed = transformer != null ? transformer.apply(record) : record;
                queue.put(transformed);
            });
        } finally {
            queue.markComplete();
        }
    }

    /**
     * Consumes records using batch accumulator for efficient sink writes.
     */
    private void consumeRecordsWithBatch(int consumerId) {
        BatchAccumulator<Record> accumulator = new BatchAccumulator<>(batchSize, batchMaxWait);

        while (running.get() || !queue.isEmpty()) {
            List<Record> batch = drainBatch(accumulator);

            if (batch.isEmpty()) {
                if (queue.isComplete() && queue.isEmpty()) {
                    break;
                }
                continue;
            }

            processBatch(batch, consumerId);
        }

        log.debug("[Consumer-{}] Finished", consumerId);
    }

    /**
     * Drains a batch from the queue using accumulator logic.
     */
    private List<Record> drainBatch(BatchAccumulator<Record> accumulator) {
        List<Record> batch = new ArrayList<>(batchSize);
        long deadline = System.currentTimeMillis() + batchMaxWait.toMillis();

        while (batch.size() < batchSize) {
            long remainingMs = deadline - System.currentTimeMillis();

            if (remainingMs <= 0 && !batch.isEmpty()) {
                break;
            }

            Record record = queue.poll();
            if (record != null) {
                batch.add(record);
                if (batch.size() == 1) {
                    deadline = System.currentTimeMillis() + batchMaxWait.toMillis();
                }
            } else if (queue.isComplete() && queue.isEmpty()) {
                break;
            }
        }

        return batch;
    }

    private void processBatch(List<Record> batch, int consumerId) {
        if (rateLimiter != null) {
            rateLimiter.acquire(batch.size());
        }

        try {
            Sink.WriteResult result = sink.writeBatch(batch);
            successCount.addAndGet(result.successCount());
            failureCount.addAndGet(result.failureCount());

            if (log.isDebugEnabled() && result.successCount() > 0) {
                log.debug("[Consumer-{}] Wrote batch of {} records", consumerId, result.successCount());
            }

            if (!result.isFullSuccess() && deadLetterQueue != null) {
                for (Sink.FailedRecord failed : result.failedRecords()) {
                    if (retryPolicy != null && retryPolicy.shouldRetry(failed.record())) {
                        Record retryRecord = new Record(
                                failed.record().key(),
                                failed.record().data(),
                                failed.record().metadata().withRetryIncrement());
                        queue.put(retryRecord);
                    } else {
                        deadLetterQueue.add(failed.record(), failed.reason());
                    }
                }
            }
        } catch (Exception e) {
            log.error("[Consumer-{}] Batch processing failed: {}", consumerId, e.getMessage());
            failureCount.addAndGet(batch.size());

            if (deadLetterQueue != null) {
                batch.forEach(r -> deadLetterQueue.add(r, e.getMessage()));
            }
        }
    }

    @Override
    public void stop() {
        log.info("Stopping pipeline: {}", name);
        running.set(false);
        if (queue != null) {
            queue.markComplete();
        }
        if (executor != null) {
            executor.shutdown();
        }
    }

    @Override
    public boolean isRunning() {
        return running.get();
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public void close() {
        stop();
        cleanup();
    }

    private void cleanup() {
        try {
            if (source != null)
                source.close();
            if (sink != null)
                sink.close();
            if (executor != null)
                executor.close();
            if (rateLimiter != null)
                rateLimiter.shutdown();
        } catch (Exception e) {
            log.warn("Error during cleanup: {}", e.getMessage());
        }
    }
}
