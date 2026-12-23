package DuelCode_backend.controller;

import DuelCode_backend.Enum.Difficulty;
import DuelCode_backend.common.ApiResponse;
import DuelCode_backend.dto.ProblemDTO;
import DuelCode_backend.dto.PublicLevelOneDTO;
import DuelCode_backend.dto.TestCaseDTO;
import DuelCode_backend.exception.ResourceNotFoundException;
import DuelCode_backend.model.Problem;
import DuelCode_backend.repository.ProblemRepository;
import DuelCode_backend.service.LevelService;
import DuelCode_backend.service.TestCaseService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Public landing-page read endpoints. They expose only public catalog data,
 * the Level 1 problem, and its PUBLIC sample test cases. Hidden tests, user
 * progress, submissions and XP are never returned here.
 */
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicController {

    private final ProblemRepository problemRepository;
    private final TestCaseService testCaseService;

    /** Static DuelCode level catalog (titles, difficulty, XP rewards). No user progress. */
    @GetMapping("/levels")
    public ApiResponse<List<Map<String, Object>>> levels() {
        List<Map<String, Object>> catalog = LevelService.catalog().stream().map(def -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("levelNumber", def.number());
            item.put("title", def.title());
            item.put("description", def.description());
            item.put("difficulty", def.difficulty().name());
            item.put("xpReward", def.xpReward());
            item.put("moduleName", def.moduleName());
            item.put("objectives", def.objectives());
            item.put("skills", def.skills());
            item.put("availablePreview", def.number() == 1);
            return item;
        }).toList();
        return ApiResponse.success(catalog);
    }

    /** Real Level 1 beginner problem, public samples only. */
    @GetMapping("/level-1")
    @Transactional(readOnly = true)
    public ApiResponse<PublicLevelOneDTO> levelOne() {
        LevelService.LevelDefinition def = LevelService.definition(1)
            .orElseThrow(() -> new ResourceNotFoundException("Level 1 is not available."));
        Problem problem = problemRepository
            .findFirstByActiveTrueAndDifficultyOrderByIdAsc(Difficulty.EASY)
            .orElseGet(() -> problemRepository.findFirstByActiveTrueOrderByIdAsc().orElse(null));
        if (problem == null) {
            throw new ResourceNotFoundException("Level 1 problem is not available yet.");
        }
        ProblemDTO problemDTO = ProblemDTO.from(problem);
        List<TestCaseDTO> samples = testCaseService.getSampleTestCases(problem.getId()).stream()
            .filter(TestCaseDTO::isSample)
            .toList();
        return ApiResponse.success(HttpStatus.OK.value(), PublicLevelOneDTO.builder()
            .levelNumber(1)
            .title(def.title())
            .description(def.description())
            .difficulty(def.difficulty().name())
            .xpReward(def.xpReward())
            .moduleName(def.moduleName())
            .problem(problemDTO)
            .sampleTestCases(samples)
            .build(), "Public Level 1 problem");
    }
}
