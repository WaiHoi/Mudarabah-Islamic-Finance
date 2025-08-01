package locationanalyzer.exception;

import locationanalyzer.dto.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.reactive.function.client.WebClientRequestException;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeoutException;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(MethodArgumentNotValidException e) {
        Map<String, String> errors = new HashMap<>();
        e.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });

        String message = "Validation failed: " + errors.toString();
        log.warn("Validation error: {}", message);

        return ResponseEntity.badRequest().body(
                new ErrorResponse("VALIDATION_ERROR", message, HttpStatus.BAD_REQUEST.value())
        );
    }

    @ExceptionHandler(LocationAnalysisException.class)
    public ResponseEntity<ErrorResponse> handleLocationAnalysisException(LocationAnalysisException e) {
        log.error("Location analysis error: {}", e.getMessage(), e);

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(
                new ErrorResponse("ANALYSIS_ERROR", e.getMessage(), HttpStatus.UNPROCESSABLE_ENTITY.value())
        );
    }

    @ExceptionHandler(ExternalServiceException.class)
    public ResponseEntity<ErrorResponse> handleExternalServiceException(ExternalServiceException e) {
        log.error("External service error: {}", e.getMessage(), e);

        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(
                new ErrorResponse("EXTERNAL_SERVICE_ERROR", e.getMessage(), HttpStatus.SERVICE_UNAVAILABLE.value())
        );
    }

    @ExceptionHandler({WebClientResponseException.class, WebClientRequestException.class})
    public ResponseEntity<ErrorResponse> handleWebClientException(Exception e) {
        log.error("External API error: {}", e.getMessage(), e);

        String message = "External service unavailable";
        if (e instanceof WebClientResponseException webClientException) {
            if (webClientException.getStatusCode().is4xxClientError()) {
                message = "Invalid request to external service";
            } else if (webClientException.getStatusCode().is5xxServerError()) {
                message = "External service error";
            }
        }

        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(
                new ErrorResponse("EXTERNAL_SERVICE_ERROR", message, HttpStatus.SERVICE_UNAVAILABLE.value())
        );
    }

    @ExceptionHandler(TimeoutException.class)
    public ResponseEntity<ErrorResponse> handleTimeoutException(TimeoutException e) {
        log.error("Timeout error: {}", e.getMessage(), e);

        return ResponseEntity.status(HttpStatus.REQUEST_TIMEOUT).body(
                new ErrorResponse("TIMEOUT_ERROR", "Request timeout. Please try again.", HttpStatus.REQUEST_TIMEOUT.value())
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception e) {
        log.error("Unexpected error occurred", e);

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                new ErrorResponse("INTERNAL_ERROR", "An unexpected error occurred. Please try again later.",
                        HttpStatus.INTERNAL_SERVER_ERROR.value())
        );
    }
}

// Custom Exceptions
class LocationAnalysisException extends RuntimeException {
    public LocationAnalysisException(String message) {
        super(message);
    }

    public LocationAnalysisException(String message, Throwable cause) {
        super(message, cause);
    }
}

class ExternalServiceException extends RuntimeException {
    public ExternalServiceException(String message) {
        super(message);
    }

    public ExternalServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}