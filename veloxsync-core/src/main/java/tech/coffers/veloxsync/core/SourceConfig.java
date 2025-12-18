package tech.coffers.veloxsync.core;

/**
 * Base interface for source configurations.
 * 
 * @author VeloxSync Team
 * @since 1.0.0
 */
public interface SourceConfig {

    /**
     * Validates the configuration.
     *
     * @throws IllegalArgumentException if the configuration is invalid
     */
    void validate();

    /**
     * Returns the batch size for reading.
     */
    default int getBatchSize() {
        return 1000;
    }
}
