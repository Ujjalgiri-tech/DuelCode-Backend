package DuelCode_Backend.common;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Consistent API response envelope.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T> {

    private boolean success;
    private int status;
    private String message;
    private T data;
    private long timestamp;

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
        return ApiResponse.<T>builder()
            .success(false).status(status).message(message)
            .data(null).timestamp(Instant.now().toEpochMilli()).build();
    }

    public static <T> ApiResponse<T> error(int status, String message, T data) {
        return ApiResponse.<T>builder()
            .success(false).status(status).message(message)
            .data(data).timestamp(Instant.now().toEpochMilli()).build();
    }
}
