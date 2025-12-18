package tech.coffers.veloxsync.engine.pipeline;

import tech.coffers.veloxsync.core.Record;
import tech.coffers.veloxsync.core.Sink;
import tech.coffers.veloxsync.core.SinkConfig;
import tech.coffers.veloxsync.core.Source;
import tech.coffers.veloxsync.core.SourceConfig;
import tech.coffers.veloxsync.engine.concurrent.VirtualThreadExecutor;
import tech.coffers.veloxsync.engine.ratelimit.RateLimiter;
import tech.coffers.veloxsync.engine.failsafe.RetryPolicy;
import tech.coffers.veloxsync.engine.failsafe.DeadLetterQueue;

import java.util.function.Function;

/**
 * Fluent builder for creating Pipeline instances.
 * 
 * <p>
 * Example usage:
 * 
 * <pre>{@code
 * Pipeline pipeline = PipelineBuilder.create("my-pipeline")
 *         .source(jdbcSource, jdbcConfig)
 *         .sink(httpSink, httpConfig)
 *         .transform(record -> transform(record))
 *         .withRateLimiter(RateLimiter.create(1000))
 *         .withRetryPolicy(RetryPolicy.exponentialBackoff(3))
 *         .withDeadLetterQueue(dlq)
 *         .build();
 * }</pre>
 *
 * @author VeloxSync Team
 * @since 1.0.0
 */
public class PipelineBuilder {

    private final String name;
    private Source<?> source;
    private SourceConfig sourceConfig;
    private Sink<?> sink;
    private SinkConfig sinkConfig;
    private Function<Record, Record> transformer;
    private RateLimiter rateLimiter;
    private RetryPolicy retryPolicy;
    private DeadLetterQueue deadLetterQueue;
    private int batchSize = 100;
    private int parallelism = Runtime.getRuntime().availableProcessors();

    private PipelineBuilder(String name) {
        this.name = name;
    }

    public static PipelineBuilder create(String name) {
        return new PipelineBuilder(name);
    }

    @SuppressWarnings("unchecked")
    public <C extends SourceConfig> PipelineBuilder source(Source<C> source, C config) {
        this.source = source;
        this.sourceConfig = config;
        return this;
    }

    @SuppressWarnings("unchecked")
    public <C extends SinkConfig> PipelineBuilder sink(Sink<C> sink, C config) {
        this.sink = sink;
        this.sinkConfig = config;
        return this;
    }

    public PipelineBuilder transform(Function<Record, Record> transformer) {
        this.transformer = transformer;
        return this;
    }

    public PipelineBuilder withRateLimiter(RateLimiter rateLimiter) {
        this.rateLimiter = rateLimiter;
        return this;
    }

    public PipelineBuilder withRetryPolicy(RetryPolicy retryPolicy) {
        this.retryPolicy = retryPolicy;
        return this;
    }

    public PipelineBuilder withDeadLetterQueue(DeadLetterQueue deadLetterQueue) {
        this.deadLetterQueue = deadLetterQueue;
        return this;
    }

    public PipelineBuilder withBatchSize(int batchSize) {
        this.batchSize = batchSize;
        return this;
    }

    public PipelineBuilder withParallelism(int parallelism) {
        this.parallelism = parallelism;
        return this;
    }

    public Pipeline build() {
        if (source == null) {
            throw new IllegalStateException("Source is required");
        }
        if (sink == null) {
            throw new IllegalStateException("Sink is required");
        }
        return new DefaultPipeline(this);
    }

    // Package-private getters for DefaultPipeline
    String getName() {
        return name;
    }

    Source<?> getSource() {
        return source;
    }

    SourceConfig getSourceConfig() {
        return sourceConfig;
    }

    Sink<?> getSink() {
        return sink;
    }

    SinkConfig getSinkConfig() {
        return sinkConfig;
    }

    Function<Record, Record> getTransformer() {
        return transformer;
    }

    RateLimiter getRateLimiter() {
        return rateLimiter;
    }

    RetryPolicy getRetryPolicy() {
        return retryPolicy;
    }

    DeadLetterQueue getDeadLetterQueue() {
        return deadLetterQueue;
    }

    int getBatchSize() {
        return batchSize;
    }

    int getParallelism() {
        return parallelism;
    }
}
