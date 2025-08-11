package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Standard error response structure for API exceptions.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ErrorResponse {
    /** Error type identifier */
    private String error;
    /** Human-readable error message */
    private String message;
    /** HTTP status code */
    private Integer status;
    /** Error timestamp in milliseconds */
    private Long timestamp;

    /**
     * Creates error response with current timestamp.
     *
     * @param error error type
     * @param message error message
     * @param status HTTP status code
     */
    public ErrorResponse(String error, String message, Integer status) {
        this.error = error;
        this.message = message;
        this.status = status;
        this.timestamp = System.currentTimeMillis();
    }
}