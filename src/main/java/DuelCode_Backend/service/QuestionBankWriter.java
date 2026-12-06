package DuelCode_Backend.service;

import DuelCode_Backend.Enum.Difficulty;
import DuelCode_Backend.Enum.ProgrammingLanguage;
import DuelCode_Backend.dto.QuestionBankEntry;
import DuelCode_Backend.model.Example;
import DuelCode_Backend.model.Module;
import DuelCode_Backend.model.Problem;
import DuelCode_Backend.model.TestCase;
import DuelCode_Backend.repository.ModuleRepository;
import DuelCode_Backend.repository.ProblemRepository;
import DuelCode_Backend.repository.TestCaseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Persists a single question-bank entry in its own transaction. Idempotent:
 * callers must check existence first; unique slug constraint is a backstop.
 */
@Service
public class QuestionBankWriter {

    public static final List<String> DEFAULT_LANGUAGES = List.of("C", "CPP", "JAVA", "PYTHON", "JAVASCRIPT");

    private final ProblemRepository problemRepository;
    private final ModuleRepository moduleRepository;
    private final TestCaseRepository testCaseRepository;

    public QuestionBankWriter(ProblemRepository problemRepository,
                              ModuleRepository moduleRepository,
                              TestCaseRepository testCaseRepository) {
        this.problemRepository = problemRepository;
        this.moduleRepository = moduleRepository;
        this.testCaseRepository = testCaseRepository;
    }

    @Transactional
    public void insert(QuestionBankEntry e) {
        Module module = resolveOrCreateModule(e.getModule());
        String slug = (e.getSlug() != null && !e.getSlug().isBlank()) ? e.getSlug() : Problem.slugify(e.getTitle());

        // legacy JSON examples string (rendered from structured examples)
        String examplesJson = renderExamplesJson(e.getExamples());

        Map<String, String> starter = new HashMap<>();
        for (String lang : DEFAULT_LANGUAGES) {
            starter.put(lang, starterCode(lang, e.getTitle()));
        }
        if (e.getStarterCode() != null) starter.putAll(e.getStarterCode());

        Set<String> tags = new HashSet<>();
        if (e.getTags() != null) tags.addAll(e.getTags());

        List<String> supported = (e.getSupportedLanguages() == null || e.getSupportedLanguages().isEmpty())
            ? DEFAULT_LANGUAGES : e.getSupportedLanguages();

        Problem problem = Problem.builder()
            .title(e.getTitle())
            .slug(slug)
            .description(e.resolveStatement())
            .difficulty(parseDifficulty(e.getDifficulty()))
            .constraints(e.getConstraints())
            .inputFormat(e.getInputFormat())
            .outputFormat(e.getOutputFormat())
            .examples(examplesJson)
            .supportedLanguages(String.join(",", supported))
            .starterCode(starter)
            .tags(tags)
            .editorial(e.getEditorial())
            .timeLimit(e.getTimeLimitSeconds() == null ? 1 : e.getTimeLimitSeconds())
            .memoryLimit(e.getMemoryLimitMb() == null ? 256 : e.getMemoryLimitMb())
            .active(e.getActive() == null || e.getActive())
            .module(module)
            .exampleList(new ArrayList<>())
            .build();

        problem = problemRepository.save(problem);

        // structured examples
        int ord = 0;
        if (e.getExamples() != null) {
            for (QuestionBankEntry.ExampleEntry ex : e.getExamples()) {
                problem.getExampleList().add(Example.builder()
                    .problem(problem)
                    .ordinal(ord++)
                    .title(ex.getTitle())
                    .input(ex.getInput())
                    .output(ex.getOutput())
                    .explanation(ex.getExplanation())
                    .build());
            }
            problem = problemRepository.save(problem);
        }

        // test cases: visible samples + hidden
        int sampleCount = 0;
        if (e.getSampleTests() != null) {
            for (QuestionBankEntry.TestCaseEntry tc : e.getSampleTests()) {
                testCaseRepository.save(TestCase.builder()
                    .problem(problem)
                    .input(tc.getInput() == null ? "" : tc.getInput())
                    .expectedOutput(tc.resolveOutput() == null ? "" : tc.resolveOutput())
                    .isSample(true)
                    .build());
                sampleCount++;
            }
        }
        // ensure at least the first examples are visible test cases
        if (sampleCount == 0 && e.getExamples() != null) {
            for (QuestionBankEntry.ExampleEntry ex : e.getExamples()) {
                testCaseRepository.save(TestCase.builder()
                    .problem(problem)
                    .input(ex.getInput() == null ? "" : ex.getInput())
                    .expectedOutput(ex.getOutput() == null ? "" : ex.getOutput())
                    .isSample(true)
                    .build());
            }
        }
        for (QuestionBankEntry.TestCaseEntry tc : e.resolveHidden()) {
            testCaseRepository.save(TestCase.builder()
                .problem(problem)
                .input(tc.getInput() == null ? "" : tc.getInput())
                .expectedOutput(tc.resolveOutput() == null ? "" : tc.resolveOutput())
                .isSample(false)
                .build());
        }
    }

    @Transactional
    public Module resolveOrCreateModule(String name) {
        String trimmed = (name == null || name.isBlank()) ? "General" : name.trim();
        return moduleRepository.findByName(trimmed)
            .orElseGet(() -> moduleRepository.save(Module.builder().name(trimmed).description("").build()));
    }

    private Difficulty parseDifficulty(String d) {
        if (d == null) return Difficulty.MEDIUM;
        try {
            return Difficulty.valueOf(d.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return Difficulty.MEDIUM;
        }
    }

    /** Escapes a JSON string value. */
    private String json(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
            .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }

    private String renderExamplesJson(List<QuestionBankEntry.ExampleEntry> examples) {
        if (examples == null || examples.isEmpty()) return "[]";
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < examples.size(); i++) {
            QuestionBankEntry.ExampleEntry ex = examples.get(i);
            if (i > 0) sb.append(',');
            sb.append("{\"title\":\"").append(json(ex.getTitle() == null ? "" : ex.getTitle()))
                .append("\",\"input\":\"").append(json(ex.getInput() == null ? "" : ex.getInput()))
                .append("\",\"output\":\"").append(json(ex.getOutput() == null ? "" : ex.getOutput()))
                .append("\",\"explanation\":\"").append(json(ex.getExplanation() == null ? "" : ex.getExplanation()))
                .append("\"}");
        }
        return sb.append(']').toString();
    }

    /** Compilable, language-specific starter scaffold. */
    public static String starterCode(String language, String title) {
        ProgrammingLanguage lang = ProgrammingLanguage.fromName(language).orElse(ProgrammingLanguage.PYTHON);
        String comment = "// " + safe(title);
        return switch (lang) {
            case C -> """
                /* %s */
                #include <stdio.h>

                int main(void) {
                    /* Read input from stdin, compute the answer, print to stdout. */
                    /* TODO: implement your solution */
                    return 0;
                }
                """.formatted(safe(title));
            case CPP -> """
                // %s
                #include <bits/stdc++.h>
                using namespace std;

                int main() {
                    ios_base::sync_with_stdio(false);
                    cin.tie(nullptr);
                    /* Read input from stdin, compute the answer, print to stdout. */
                    /* TODO: implement your solution */
                    return 0;
                }
                """.formatted(safe(title));
            case JAVA -> """
                // %s
                public class Main {
                    public static void main(String[] args) throws Exception {
                        java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(System.in));
                        /* Read input, compute the answer, print to stdout. */
                        /* TODO: implement your solution */
                    }
                }
                """.formatted(safe(title));
            case PYTHON -> """
                # %s
                import sys

                def main() -> None:
                    data = sys.stdin.read().split()
                    # TODO: implement your solution using `data`
                    # print(answer)
                    pass

                if __name__ == "__main__":
                    main()
                """.formatted(safe(title));
            case JAVASCRIPT -> """
                // %s
                const fs = require('fs');

                function main() {
                  const input = fs.readFileSync(0, 'utf8');
                  // TODO: implement your solution
                }

                main();
                """.formatted(safe(title));
        };
    }

    private static String safe(String s) {
        return s == null ? "" : s.replaceAll("[\\r\\n]", " ");
    }
}
