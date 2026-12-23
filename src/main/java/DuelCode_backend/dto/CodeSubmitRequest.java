package DuelCode_backend.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request for POST /api/code/submit. Only problemId + sourceCode + language
 * are accepted; test cases are always loaded from the database on the server.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CodeSubmitRequest {

    @NotNull(message = "problemId is required.")
    @JsonAlias("questionId")
    private Long problemId;

    @NotBlank(message = "Source code cannot be empty.")
    @Size(max = 100_000, message = "Source code is too large (max 100 KB).")
    private String sourceCode;

    @NotBlank(message = "Unsupported programming language.")
    private String language;
}
