package DuelCode_backend.controller;

import DuelCode_backend.common.ApiResponse;
import DuelCode_backend.dto.PageResponse;
import DuelCode_backend.dto.ProblemDTO;
import DuelCode_backend.dto.TestCaseDTO;
import DuelCode_backend.Enum.Difficulty;
import DuelCode_backend.service.ProblemService;
import DuelCode_backend.service.TestCaseService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Question-bank API. Read-only; admin creation/management remains on
 * /api/problems. Only ACTIVE questions are listed; hidden test cases are never
 * exposed (only public samples).
 */
@RequestMapping("/api/questions")
@RestController
@RequiredArgsConstructor
public class QuestionController {

    private final ProblemService problemService;
    private final TestCaseService testCaseService;

    @GetMapping
    public ApiResponse<PageResponse<ProblemDTO>> list(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(defaultValue = "id,asc") String sort,
        @RequestParam(required = false) Difficulty difficulty,
        @RequestParam(required = false) String title,
        @RequestParam(required = false) Long moduleId) {
        int safeSize = Math.min(Math.max(size, 1), 200);
        Pageable pageable = PageRequest.of(Math.max(page, 0), safeSize, parseSort(sort));
        return ApiResponse.success(PageResponse.from(problemService.getQuestions(pageable, difficulty, title, moduleId)));
    }

    @GetMapping("/{id}")
    public ApiResponse<ProblemDTO> getById(@PathVariable Long id) {
        return ApiResponse.success(problemService.getProblem(id));
    }

    @GetMapping("/slug/{slug}")
    public ApiResponse<ProblemDTO> getBySlug(@PathVariable String slug) {
        return ApiResponse.success(problemService.getProblemBySlug(slug));
    }

    @GetMapping("/module/{moduleId}")
    public ApiResponse<PageResponse<ProblemDTO>> byModule(
        @PathVariable Long moduleId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(defaultValue = "id,asc") String sort,
        @RequestParam(required = false) Difficulty difficulty) {
        int safeSize = Math.min(Math.max(size, 1), 200);
        Pageable pageable = PageRequest.of(Math.max(page, 0), safeSize, parseSort(sort));
        return ApiResponse.success(PageResponse.from(problemService.getQuestions(pageable, difficulty, null, moduleId)));
    }

    /** Public sample test cases only (never hidden). */
    @GetMapping("/{id}/testcases")
    public ApiResponse<List<TestCaseDTO>> sampleTestCases(@PathVariable Long id) {
        return ApiResponse.success(testCaseService.getSampleTestCases(id));
    }

    private Sort parseSort(String sort) {
        if (sort == null || sort.isBlank()) return Sort.by(Sort.Direction.ASC, "id");
        String[] parts = sort.split(",");
        String property = parts[0].trim();
        if (parts.length >= 2) {
            try {
                return Sort.by(Sort.Direction.fromString(parts[1].trim()), property);
            } catch (IllegalArgumentException ignored) {
                return Sort.by(property);
            }
        }
        return Sort.by(property);
    }
}
