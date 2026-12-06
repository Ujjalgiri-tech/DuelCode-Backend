package DuelCode_Backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Submit a solution against a question. Language can be given as a Judge0
 * numeric {@code languageId} or a canonical {@code programmingLanguage} name;
 * at least one is required and both are validated server-side.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubmitSolutionRequest {

    /** Question/problem id. */
    @NotNull(message = "questionId is required")
    private Long questionId;

    @NotBlank(message = "sourceCode is required")
    @Size(max = 262_144, message = "sourceCode must not exceed 256 KB")
    private String sourceCode;

    /** Judge0 numeric language id (preferred), from GET /api/languages. */
    private Integer languageId;

    /** Canonical language name fallback, e.g. JAVA / PYTHON / CPP / C / JAVASCRIPT. */
    @Size(max = 50)
    private String programmingLanguage;
}
