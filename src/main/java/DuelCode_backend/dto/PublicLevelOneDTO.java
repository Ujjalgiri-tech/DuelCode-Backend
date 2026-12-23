package DuelCode_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Public Level 1 preview: the real Level 1 problem, its public sample test
 * cases only, and catalog metadata. No user progress and no hidden tests.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PublicLevelOneDTO {

    private int levelNumber;
    private String title;
    private String description;
    private String difficulty;
    private int xpReward;
    private String moduleName;
    private ProblemDTO problem;
    private List<TestCaseDTO> sampleTestCases;
}
