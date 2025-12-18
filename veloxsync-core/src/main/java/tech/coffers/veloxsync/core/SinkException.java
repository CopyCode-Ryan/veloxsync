package tech.coffers.veloxsync.core;

/**
 * Exception thrown when sink operations fail.
 * 
 * @author VeloxSync Team
 * @since 1.0.0
 */
public class SinkException extends RuntimeException {

    public SinkException(String message) {
        super(message);
    }

    public SinkException(String message, Throwable cause) {
        super(message, cause);
    }

    public SinkException(Throwable cause) {
        super(cause);
    }
}
