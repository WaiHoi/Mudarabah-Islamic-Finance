package locationanalyzer.exception;

/**
 * Custom exception for location analysis specific errors.
 */
public class LocationAnalysisException extends Throwable {

    /**
     * Creates a new location analysis exception.
     *
     * @param message error message
     */
    public LocationAnalysisException(String message) {
        super(message);
    }

    /**
     * Creates a new location analysis exception with cause.
     *
     * @param message error message
     * @param cause root cause exception
     */
    public LocationAnalysisException(String message, Throwable cause) {
        super(message, cause);
    }
}