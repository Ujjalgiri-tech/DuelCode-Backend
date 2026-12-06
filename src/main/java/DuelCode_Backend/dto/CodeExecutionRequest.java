package DuelCode_Backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request to execute arbitrary code once against custom input (Run Code).
 * Code is always executed inside Judge0's sandbox, never on this server.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CodeExecutionRequest {

    @NotBlank(message = "sourceCode is required")
    @Size(max = 262_144, message = "sourceCode must not exceed 256 KB")
    private String sourceCode;

    /** Judge0 numeric language id, as returned by GET /api/languages. */
    @NotNull(message = "languageId is required")
    private Integer languageId;

    /** Custom standard input for the program (may be empty). */
    @Size(max = 1_048_576, message = "input must not exceed 1 MB")
    private String input;

    /** Optional per-request CPU limit (seconds); clamped to a safe maximum. */
    @Positive
    private Double timeLimitSeconds;

    /** Optional per-request memory limit (MB); clamped to a safe maximum. */
    @Positive
    private Integer memoryLimitMb;
}
