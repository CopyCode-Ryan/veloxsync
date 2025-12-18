package tech.coffers.veloxsync.core;

/**
 * Exception thrown when source operations fail.
 * 
 * @author VeloxSync Team
 * @since 1.0.0
 */
public class SourceException extends RuntimeException {

    public SourceException(String message) {
        super(message);
    }

    public SourceException(String message, Throwable cause) {
        super(message, cause);
    }

    public SourceException(Throwable cause) {
        super(cause);
    }
}
