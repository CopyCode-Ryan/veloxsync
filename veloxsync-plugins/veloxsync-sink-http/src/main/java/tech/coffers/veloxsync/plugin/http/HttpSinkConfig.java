package tech.coffers.veloxsync.plugin.http;

import tech.coffers.veloxsync.core.SinkConfig;

import java.util.HashMap;
import java.util.Map;

/**
 * Configuration for HTTP data sink.
 * 
 * @author VeloxSync Team
 * @since 1.0.0
 */
public class HttpSinkConfig implements SinkConfig {

    private final String endpoint;
    private final String method;
    private final Map<String, String> headers;
    private final int timeoutMs;
    private final int batchSize;
    private final int maxRetries;

    private HttpSinkConfig(Builder builder) {
        this.endpoint = builder.endpoint;
        this.method = builder.method;
        this.headers = Map.copyOf(builder.headers);
        this.timeoutMs = builder.timeoutMs;
        this.batchSize = builder.batchSize;
        this.maxRetries = builder.maxRetries;
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public void validate() {
        if (endpoint == null || endpoint.isBlank()) {
            throw new IllegalArgumentException("Endpoint is required");
        }
        if (!endpoint.startsWith("http://") && !endpoint.startsWith("https://")) {
            throw new IllegalArgumentException("Endpoint must start with http:// or https://");
        }
    }

    @Override
    public int getBatchSize() {
        return batchSize;
    }

    @Override
    public int getMaxRetries() {
        return maxRetries;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public String getMethod() {
        return method;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public int getTimeoutMs() {
        return timeoutMs;
    }

    public static class Builder {
        private String endpoint;
        private String method = "POST";
        private Map<String, String> headers = new HashMap<>();
        private int timeoutMs = 30000;
        private int batchSize = 100;
        private int maxRetries = 3;

        public Builder endpoint(String endpoint) {
            this.endpoint = endpoint;
            return this;
        }

        public Builder method(String method) {
            this.method = method;
            return this;
        }

        public Builder header(String key, String value) {
            this.headers.put(key, value);
            return this;
        }

        public Builder headers(Map<String, String> headers) {
            this.headers.putAll(headers);
            return this;
        }

        public Builder timeoutMs(int timeoutMs) {
            this.timeoutMs = timeoutMs;
            return this;
        }

        public Builder batchSize(int batchSize) {
            this.batchSize = batchSize;
            return this;
        }

        public Builder maxRetries(int maxRetries) {
            this.maxRetries = maxRetries;
            return this;
        }

        public HttpSinkConfig build() {
            HttpSinkConfig config = new HttpSinkConfig(this);
            config.validate();
            return config;
        }
    }
}
