package DuelCode_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Request for POST /api/code/run (custom input only, never hidden tests). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CodeRunRequest {

    @NotBlank(message = "Source code cannot be empty.")
    @Size(max = 100_000, message = "Source code is too large (max 100 KB).")
    private String sourceCode;

    /** Canonical language: PYTHON, JAVA, C or CPP (aliases like "python" accepted). */
    @NotBlank(message = "Unsupported programming language.")
    private String language;

    /** Optional problem id; enables sample expected-output verification for Run. */
    private Long problemId;

    /** Custom standard input; may be empty. */
    @Size(max = 1_000_000, message = "Input is too large.")
    private String input;

    /** Optional per-request time limit in seconds (clamped to provider limits). */
    @Positive(message = "timeLimitSeconds must be positive.")
    private Double timeLimitSeconds;

    /** Optional per-request memory limit in MB (clamped to provider limits). */
    @Positive(message = "memoryLimitMb must be positive.")
    private Integer memoryLimitMb;
}
