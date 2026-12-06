package DuelCode_Backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubmissionRequest {

    @NotNull(message = "problemId is required")
    private Long problemId;

    @NotBlank(message = "sourceCode is required")
    @Size(max = 1_000_000, message = "sourceCode is too large")
    private String sourceCode;

    @NotBlank(message = "programmingLanguage is required")
    @Size(max = 50)
    private String programmingLanguage; // e.g. JAVA, PYTHON, CPP, JAVASCRIPT...

    private Long contestId; // optional contest context
}
