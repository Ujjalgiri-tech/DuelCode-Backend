package DuelCode_Backend.dto;

import DuelCode_Backend.Enum.Difficulty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProblemRequest {

    @NotBlank(message = "Title is required")
    @Size(max = 200, message = "Title must not exceed 200 characters")
    private String title;

    @Size(max = 220, message = "Slug must not exceed 220 characters")
    @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$", message = "Slug must be lowercase kebab-case")
    private String slug;

    @NotBlank(message = "Description is required")
    @Size(max = 20000, message = "Description must not exceed 20000 characters")
    private String description;

    @NotNull(message = "Difficulty is required")
    private Difficulty difficulty;

    @Size(max = 4000)
    private String constraints;

    @Size(max = 2000)
    private String inputFormat;

    @Size(max = 2000)
    private String outputFormat;

    @Size(max = 20000)
    private String examples;

    private List<String> supportedLanguages;

    /** Language-specific starter code keyed by canonical language. */
    private Map<String, String> starterCode;

    private List<@NotBlank String> tags;

    @Size(max = 20000)
    private String editorial;

    @Positive(message = "Time limit must be positive (seconds)")
    private Integer timeLimit;

    @Positive(message = "Memory limit must be positive (MB)")
    private Integer memoryLimit;

    private Boolean active;

    private Long moduleId;
}
