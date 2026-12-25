package DuelCode_backend.common;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

/**
 * Consistent API envelope for success and error responses.
 *
 * Error responses carry safe, user-facing details only: message, errorCode,
 * optional fieldErrors and correlation data. Stack traces, SQL and secrets are
 * never placed in this envelope.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T> {

    private boolean success;
    private int status;
    private String message;
    private String errorCode;
    private T data;
    private Map<String, String> fieldErrors;
    private Long timestamp;
    private String requestPath;
    private String traceId;

    public static <T> ApiResponse<T> success() {
        return success(null);
    }

    public static <T> ApiResponse<T> success(T data) {
        return ApiResponse.<T>builder()
            .success(true).status(200).message("Success")
            .data(data).timestamp(Instant.now().toEpochMilli()).build();
    }

    public static <T> ApiResponse<T> success(int status, T data, String message) {
        return ApiResponse.<T>builder()
            .success(true).status(status).message(message)
            .data(data).timestamp(Instant.now().toEpochMilli()).build();
    }

    public static <T> ApiResponse<T> error(int status, String message) {
        return error(status, message, null, null, null, null);
    }

    public static <T> ApiResponse<T> error(int status, String message, T data) {
        return ApiResponse.<T>builder()
            .success(false).status(status).message(message)
            .data(data).timestamp(Instant.now().toEpochMilli()).build();
    }

    public static <T> ApiResponse<T> error(int status, String message, String errorCode,
                                           Map<String, String> fieldErrors,
                                           String requestPath, String traceId) {
        return ApiResponse.<T>builder()
            .success(false).status(status).message(message)
            .errorCode(errorCode)
            .fieldErrors(fieldErrors)
            .data(null)
            .timestamp(Instant.now().toEpochMilli())
            .requestPath(requestPath)
            .traceId(traceId)
            .build();
    }
}
