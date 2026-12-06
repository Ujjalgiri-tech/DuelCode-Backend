package DuelCode_Backend.dto;

import DuelCode_Backend.Enum.Difficulty;
import DuelCode_Backend.model.Problem;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Public problem view. Contains only PUBLIC sample data; hidden test cases are
 * never included. createdBy exposes only the creator's id/username.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProblemDTO {

    private Long id;
    private String title;
    private String description;
    private Difficulty difficulty;
    private String constraints;
    private String inputFormat;
    private String outputFormat;
    private String examples;
    private List<String> supportedLanguages;
    private Integer timeLimit;
    private Integer memoryLimit;
    private Long createdById;
    private String createdBy;
    private Long moduleId;
    private String moduleName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ProblemDTO from(Problem problem) {
        if (problem == null) {
            return null;
        }
        List<String> langs = problem.getSupportedLanguages() == null
            ? List.of()
            : Arrays.stream(problem.getSupportedLanguages().split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toList());
        Long createdById = problem.getCreatedBy() == null ? null : problem.getCreatedBy().getId();
        String createdBy = problem.getCreatedBy() == null ? null : problem.getCreatedBy().getUsername();
        return ProblemDTO.builder()
            .id(problem.getId())
            .title(problem.getTitle())
            .description(problem.getDescription())
            .difficulty(problem.getDifficulty())
            .constraints(problem.getConstraints())
            .inputFormat(problem.getInputFormat())
            .outputFormat(problem.getOutputFormat())
            .examples(problem.getExamples())
            .supportedLanguages(langs)
            .timeLimit(problem.getTimeLimit())
            .memoryLimit(problem.getMemoryLimit())
            .createdById(createdById)
            .createdBy(createdBy)
            .moduleId(problem.getModule() == null ? null : problem.getModule().getId())
            .moduleName(problem.getModule() == null ? null : problem.getModule().getName())
            .createdAt(problem.getCreatedAt())
            .updatedAt(problem.getUpdatedAt())
            .build();
    }
}
