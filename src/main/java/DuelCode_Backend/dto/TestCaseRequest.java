package DuelCode_Backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TestCaseRequest {

    @NotNull(message = "problemId is required")
    private Long problemId;

    @NotNull(message = "input is required (may be empty string)")
    private String input;

    @NotNull(message = "expectedOutput is required (may be empty string)")
    private String expectedOutput;

    @NotNull(message = "isSample is required")
    private Boolean isSample;
}
