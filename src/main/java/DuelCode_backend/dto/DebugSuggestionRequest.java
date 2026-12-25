package DuelCode_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request for optional debugging suggestions. It carries only data the user
 * already has: their source code, problem id, their own custom input/output or
 * compiler/runtime diagnostics. Hidden test cases are never sent to this
 * endpoint or to any AI provider.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DebugSuggestionRequest {

    @NotBlank(message = "Source code cannot be empty.")
    @Size(max = 100_000, message = "Source code is too large (max 100 KB).")
    private String sourceCode;

    @NotBlank(message = "Programming language is required.")
    private String language;

    /** Optional problem id; only the public problem statement is loaded server-side. */
    private Long problemId;

    /** Optional verdict/category from the user's own run or submission. */
    private String verdict;

    /** Compiler diagnostics from the user's own run/submission. */
    @Size(max = 20_000)
    private String compilationOutput;

    /** Runtime diagnostics from the user's own run. */
    @Size(max = 20_000)
    private String stderr;

    /** User's custom input (Run mode only; never hidden test input). */
    @Size(max = 50_000)
    private String customInput;

    /** User's custom output (Run mode only; never hidden expected output). */
    @Size(max = 20_000)
    private String customOutput;
}
