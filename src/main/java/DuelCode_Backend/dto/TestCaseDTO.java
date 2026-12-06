package DuelCode_Backend.dto;

import DuelCode_Backend.model.TestCase;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TestCaseDTO {

    private Long id;
    private Long problemId;
    private String input;
    private String expectedOutput;
    private boolean isSample;
    private LocalDateTime createdAt;

    public static TestCaseDTO from(TestCase testCase) {
        if (testCase == null) {
            return null;
        }
        return TestCaseDTO.builder()
            .id(testCase.getId())
            .problemId(testCase.getProblem() == null ? null : testCase.getProblem().getId())
            .input(testCase.getInput())
            .expectedOutput(testCase.getExpectedOutput())
            .isSample(testCase.isSample())
            .createdAt(testCase.getCreatedAt())
            .build();
    }
}
