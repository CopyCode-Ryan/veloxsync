package tech.coffers.veloxsync.core;

/**
 * Base interface for sink configurations.
 * 
 * @author VeloxSync Team
 * @since 1.0.0
 */
public interface SinkConfig {

    /**
     * Validates the configuration.
     *
     * @throws IllegalArgumentException if the configuration is invalid
     */
    void validate();

    /**
     * Returns the batch size for writing.
     */
    default int getBatchSize() {
        return 100;
    }

    /**
     * Returns the maximum number of retries for failed writes.
     */
    default int getMaxRetries() {
        return 3;
    }
}
