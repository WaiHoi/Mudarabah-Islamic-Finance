package locationanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import io.swagger.v3.oas.annotations.media.Schema;

// Standard error response structure for API exceptions
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Error response")
public class ErrorResponse {
    @Schema(description = "Error type identifier")
    private String error;

    @Schema(description = "Human-readable error message")
    private String message;

    @Schema(description = "HTTP status code")
    private Integer status;

    @Schema(description = "Error timestamp in milliseconds")
    private Long timestamp;

    // Creates error response with current timestamp
    public ErrorResponse(String error, String message, Integer status) {
        this.error = error;
        this.message = message;
        this.status = status;
        this.timestamp = System.currentTimeMillis();
    }
}