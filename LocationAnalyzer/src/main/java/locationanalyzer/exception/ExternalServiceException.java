package locationanalyzer.exception;

/**
 * Custom exception for external service communication errors.
 */
public class ExternalServiceException extends Throwable {

    /**
     * Creates a new external service exception.
     *
     * @param message error message
     */
    public ExternalServiceException(String message) {
        super(message);
    }

    /**
     * Creates a new external service exception with cause.
     *
     * @param message error message
     * @param cause root cause exception
     */
    public ExternalServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}