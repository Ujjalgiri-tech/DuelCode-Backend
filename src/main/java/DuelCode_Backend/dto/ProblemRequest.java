package DuelCode_Backend.dto;

import DuelCode_Backend.Enum.Difficulty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProblemRequest {

    @NotBlank(message = "Title is required")
    @Size(max = 200, message = "Title must not exceed 200 characters")
    private String title;

    @NotBlank(message = "Description is required")
    @Size(max = 10000, message = "Description must not exceed 10000 characters")
    private String description;

    @NotNull(message = "Difficulty is required")
    private Difficulty difficulty;

    @Size(max = 2000)
    private String constraints;

    @Size(max = 2000)
    private String inputFormat;

    @Size(max = 2000)
    private String outputFormat;

    @Size(max = 10000)
    private String examples;

    private List<String> supportedLanguages;

    @Positive(message = "Time limit must be positive (seconds)")
    private Integer timeLimit;

    @Positive(message = "Memory limit must be positive (MB)")
    private Integer memoryLimit;

    private Long moduleId;
}
