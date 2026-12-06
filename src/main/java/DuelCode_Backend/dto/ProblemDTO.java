package DuelCode_Backend.dto;

import DuelCode_Backend.Enum.Difficulty;
import DuelCode_Backend.model.Problem;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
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
    private String slug;
    private String description;
    private Difficulty difficulty;
    private String constraints;
    private String inputFormat;
    private String outputFormat;
    /** Legacy raw examples payload (kept for backward compatibility). */
    private String examples;
    /** Structured public examples. */
    private List<ExampleDTO> exampleList;
    private List<String> supportedLanguages;
    /** Language-specific starter code keyed by canonical language. */
    private Map<String, String> starterCode;
    private List<String> tags;
    private String editorial;
    private Boolean active;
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

        List<ExampleDTO> examples = new ArrayList<>();
        if (problem.getExampleList() != null) {
            examples = problem.getExampleList().stream()
                .sorted(Comparator.comparing(e -> e.getOrdinal() == null ? 0 : e.getOrdinal()))
                .map(ExampleDTO::from).collect(Collectors.toList());
        }

        Map<String, String> starter = problem.getStarterCode() == null
            ? new HashMap<>() : new HashMap<>(problem.getStarterCode());
        List<String> tags = problem.getTags() == null ? List.of()
            : problem.getTags().stream().sorted().collect(Collectors.toList());

        return ProblemDTO.builder()
            .id(problem.getId())
            .title(problem.getTitle())
            .slug(problem.getSlug())
            .description(problem.getDescription())
            .difficulty(problem.getDifficulty())
            .constraints(problem.getConstraints())
            .inputFormat(problem.getInputFormat())
            .outputFormat(problem.getOutputFormat())
            .examples(problem.getExamples())
            .exampleList(examples)
            .supportedLanguages(langs)
            .starterCode(starter)
            .tags(tags)
            .editorial(problem.getEditorial())
            .active(problem.getActive())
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

    /** Sorted tag set helper. */
    public List<String> getTags() {
        return tags == null ? List.of() : tags;
    }

    static TreeSet<String> noop() { return new TreeSet<>(); }
}
