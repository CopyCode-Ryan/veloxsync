package tech.coffers.veloxsync.plugin.http;

import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tech.coffers.veloxsync.core.Record;
import tech.coffers.veloxsync.core.Sink;
import tech.coffers.veloxsync.core.SinkException;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * HTTP-based data sink implementation.
 * 
 * <p>
 * Features:
 * <ul>
 * <li>Batch JSON posting</li>
 * <li>Configurable timeouts and headers</li>
 * <li>Connection pooling</li>
 * </ul>
 *
 * @author VeloxSync Team
 * @since 1.0.0
 */
public class HttpSink implements Sink<HttpSinkConfig> {

    private static final Logger log = LoggerFactory.getLogger(HttpSink.class);
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");

    private HttpSinkConfig config;
    private OkHttpClient client;
    private ObjectMapper objectMapper;

    @Override
    public void init(HttpSinkConfig config) throws SinkException {
        this.config = config;
        config.validate();

        this.client = new OkHttpClient.Builder()
                .connectTimeout(config.getTimeoutMs(), TimeUnit.MILLISECONDS)
                .writeTimeout(config.getTimeoutMs(), TimeUnit.MILLISECONDS)
                .readTimeout(config.getTimeoutMs(), TimeUnit.MILLISECONDS)
                .connectionPool(new ConnectionPool(10, 5, TimeUnit.MINUTES))
                .build();

        this.objectMapper = new ObjectMapper();
        log.info("HTTP sink initialized: {}", config.getEndpoint());
    }

    @Override
    public void write(Record record) throws SinkException {
        writeBatch(List.of(record));
    }

    @Override
    public WriteResult writeBatch(List<Record> records) throws SinkException {
        if (records.isEmpty()) {
            return WriteResult.success(0);
        }

        List<FailedRecord> failedRecords = new ArrayList<>();
        int successCount = 0;

        try {
            // Convert records to JSON
            List<Map<String, Object>> payload = records.stream()
                    .map(Record::data)
                    .toList();

            String json = objectMapper.writeValueAsString(payload);

            RequestBody body = RequestBody.create(json, JSON);
            Request.Builder requestBuilder = new Request.Builder()
                    .url(config.getEndpoint())
                    .method(config.getMethod(), body);

            // Add custom headers
            for (Map.Entry<String, String> header : config.getHeaders().entrySet()) {
                requestBuilder.header(header.getKey(), header.getValue());
            }

            Request request = requestBuilder.build();

            try (Response response = client.newCall(request).execute()) {
                if (response.isSuccessful()) {
                    successCount = records.size();
                    log.debug("Successfully wrote {} records", successCount);
                } else {
                    String errorBody = response.body() != null ? response.body().string() : "No body";
                    log.warn("HTTP request failed: {} - {}", response.code(), errorBody);

                    // Mark all records as failed
                    for (Record record : records) {
                        failedRecords.add(new FailedRecord(
                                record,
                                "HTTP " + response.code() + ": " + errorBody,
                                null));
                    }
                }
            }
        } catch (IOException e) {
            log.error("Failed to write batch: {}", e.getMessage());
            for (Record record : records) {
                failedRecords.add(new FailedRecord(record, e.getMessage(), e));
            }
        }

        if (failedRecords.isEmpty()) {
            return WriteResult.success(successCount);
        }
        return new WriteResult(successCount, failedRecords.size(), failedRecords);
    }

    @Override
    public void flush() throws SinkException {
        // HTTP is synchronous, no buffering
    }

    @Override
    public String getSinkType() {
        return "http";
    }

    @Override
    public void close() {
        if (client != null) {
            client.dispatcher().executorService().shutdown();
            client.connectionPool().evictAll();
            log.info("HTTP sink closed");
        }
    }
}
