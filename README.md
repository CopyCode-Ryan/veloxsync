# VeloxSync

High-performance data synchronization platform using Java 21 Virtual Threads.

## Features

- 🚀 **Virtual Threads** - Handle millions of concurrent tasks with minimal memory
- 🔄 **Backpressure** - Bounded queues prevent OutOfMemoryError
- ⏱️ **Rate Limiting** - Token bucket algorithm for controlled throughput
- 🔁 **Retry with Backoff** - Exponential backoff for transient failures
- 📬 **Dead Letter Queue** - Capture failed records for inspection
- 🔌 **Plugin Architecture** - Extensible source/sink connectors

## Modules

| Module | Description |
|--------|-------------|
| `veloxsync-core` | Core interfaces (Record, Source, Sink) |
| `veloxsync-engine` | Execution engine with Virtual Threads |
| `veloxsync-plugins` | Plugin parent module |
| `veloxsync-source-jdbc` | JDBC read plugin |
| `veloxsync-sink-http` | HTTP write plugin |
| `veloxsync-server` | Spring Boot entry point |
| `veloxsync-enterprise` | Enterprise extensions (future) |

## Requirements

- Java 21+
- Maven 3.8+

## Quick Start

```bash
# Build the project
./mvnw clean install

# Run the server
./mvnw spring-boot:run -pl veloxsync-server
```

## Example Usage

```java
Pipeline pipeline = PipelineBuilder.create("jdbc-to-http")
    .source(new JdbcSource(), JdbcSourceConfig.builder()
        .jdbcUrl("jdbc:mysql://localhost:3306/db")
        .username("user")
        .password("pass")
        .table("users")
        .build())
    .sink(new HttpSink(), HttpSinkConfig.builder()
        .endpoint("https://api.example.com/users")
        .header("Authorization", "Bearer token")
        .build())
    .withRateLimiter(RateLimiter.create(1000))
    .withRetryPolicy(RetryPolicy.exponentialBackoff(3))
    .withDeadLetterQueue(new InMemoryDeadLetterQueue())
    .build();

Pipeline.PipelineResult result = pipeline.execute();
System.out.println("Synced " + result.successCount() + " records");
```

## License

Apache License 2.0

---

**© 2024 Coffers Tech**
