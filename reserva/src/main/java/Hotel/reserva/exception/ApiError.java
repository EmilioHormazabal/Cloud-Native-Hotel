package Hotel.reserva.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiError {
    private LocalDateTime timestamp;
    private int status;
    private String error;
    private String code;
    private String message;
    private Map<String, String> validations;
    private String path;

    public ApiError(LocalDateTime timestamp, int status, String error, String code, String message,
            Map<String, String> validations, String path) {
        this.timestamp = timestamp;
        this.status = status;
        this.error = error;
        this.code = code;
        this.message = message;
        this.validations = validations;
        this.path = path;
    }

    public ApiError(LocalDateTime timestamp, int status, String error, String message, Map<String, String> validations) {
        this(timestamp, status, error, null, message, validations, null);
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public int getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public Map<String, String> getValidations() {
        return validations;
    }

    public String getPath() {
        return path;
    }
}
