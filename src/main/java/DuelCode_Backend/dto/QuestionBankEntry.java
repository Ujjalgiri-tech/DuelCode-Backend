package DuelCode_Backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * Structured question-bank record (seed JSON / import API). One object per
 * question. Reused for parsing the bundled dataset and for batched imports.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuestionBankEntry {

    private String module;
    private String title;
    private String slug;
    /** Problem statement. */
    private String statement;
    /** Alias for statement. */
    private String description;
    private String difficulty; // EASY | MEDIUM | HARD
    private String constraints;
    private String inputFormat;
    private String outputFormat;
    private List<String> tags;
    private String editorial;
    private Integer timeLimitSeconds;
    private Integer memoryLimitMb;
    private List<String> supportedLanguages;
    private List<ExampleEntry> examples;
    private List<TestCaseEntry> sampleTests; // visible evaluation test cases
    private List<TestCaseEntry> hiddenTests;  // hidden evaluation test cases (>=5)
    /** Alias for hiddenTests. */
    private List<TestCaseEntry> testCases;
    private Map<String, String> starterCode;
    private Boolean active;

    public String resolveStatement() {
        return statement != null && !statement.isBlank() ? statement : description;
    }

    public List<TestCaseEntry> resolveHidden() {
        if (hiddenTests != null && !hiddenTests.isEmpty()) return hiddenTests;
        return testCases == null ? List.of() : testCases;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExampleEntry {
        private String title;
        private String input;
        private String output;
        private String explanation;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TestCaseEntry {
        private String input;
        private String output;
        /** Alias for output. */
        private String expectedOutput;

        public String resolveOutput() {
            return output != null ? output : expectedOutput;
        }
    }
}
