package DuelCode_backend.controller;

import DuelCode_backend.common.ApiResponse;
import DuelCode_backend.dto.AssessmentStartDTO;
import DuelCode_backend.dto.CodeExecutionRequest;
import DuelCode_backend.dto.CodeExecutionResponse;
import DuelCode_backend.dto.LevelDetailDTO;
import DuelCode_backend.dto.LevelMapDTO;
import DuelCode_backend.dto.LevelResultDTO;
import DuelCode_backend.dto.SubmissionDTO;
import DuelCode_backend.dto.SubmissionRequest;
import DuelCode_backend.dto.SubmitSolutionRequest;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.judge0.dto.Judge0SubmissionResponse;
import DuelCode_backend.judge0.service.Judge0Service;
import DuelCode_backend.model.UserLevel;
import DuelCode_backend.service.AdaptiveLearningService;
import DuelCode_backend.service.ExecutionRateLimiter;
import DuelCode_backend.service.LanguageService;
import DuelCode_backend.service.LevelService;
import DuelCode_backend.service.SubmissionService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Personalized learning-path API. All progression is resolved from the
 * authenticated user (JWT) and validated on the server; the frontend cannot
 * unlock levels. Existing endpoints keep their paths and DTO shapes, with
 * richer level content fields added.
 */
@RestController
@RequestMapping("/api/levels")
public class LevelController {

    private static final double MAX_TIME_LIMIT_SECONDS = 30.0;
    private static final int MAX_MEMORY_LIMIT_MB = 1024;
    private static final double DEFAULT_TIME_LIMIT_SECONDS = 5.0;
    private static final int DEFAULT_MEMORY_LIMIT_KB = 256 * 1024;

    private final LevelService levelService;
    private final AdaptiveLearningService learningService;
    private final SubmissionService submissionService;
    private final Judge0Service judge0Service;
    private final LanguageService languageService;
    private final ExecutionRateLimiter rateLimiter;

    public LevelController(LevelService levelService,
                           AdaptiveLearningService learningService,
                           SubmissionService submissionService,
                           Judge0Service judge0Service,
                           LanguageService languageService,
                           ExecutionRateLimiter rateLimiter) {
        this.levelService = levelService;
        this.learningService = learningService;
        this.submissionService = submissionService;
        this.judge0Service = judge0Service;
        this.languageService = languageService;
        this.rateLimiter = rateLimiter;
    }

    @GetMapping("/map")
    public ApiResponse<LevelMapDTO> getLevelMap(Authentication authentication) {
        return ApiResponse.success(levelService.getMap(authentication.getName()));
    }

    @GetMapping("/current")
    public ApiResponse<LevelDetailDTO> getCurrentLevel(Authentication authentication) {
        return ApiResponse.success(levelService.getCurrent(authentication.getName()));
    }

    /** Start (or resume) the initial assessment; kept for existing callers. */
    @PostMapping("/start")
    public ApiResponse<AssessmentStartDTO> startLevel(Authentication authentication) {
        return ApiResponse.success(learningService.startAssessment(authentication.getName()));
    }

    @GetMapping("/{levelNumber}")
    public ApiResponse<LevelDetailDTO> getLevelDetails(@PathVariable("levelNumber") Integer levelNumber,
                                                       Authentication authentication) {
        return ApiResponse.success(levelService.getDetail(authentication.getName(), levelNumber));
    }

    /** Start a specific level. Locked levels are rejected by the backend. */
    @PostMapping("/{levelNumber}/start")
    public ApiResponse<LevelDetailDTO> startSpecificLevel(@PathVariable("levelNumber") Integer levelNumber,
                                                          Authentication authentication) {
        return ApiResponse.success(levelService.startLevel(authentication.getName(), levelNumber));
    }

    /** Run code for the level's assigned question against custom input (Judge0). */
    @PostMapping("/{levelNumber}/run")
    public ApiResponse<CodeExecutionResponse> runLevelCode(@PathVariable("levelNumber") Integer levelNumber,
                                                           @RequestBody CodeExecutionRequest request,
                                                           Authentication authentication) {
        String email = authentication.getName();
        rateLimiter.checkAndRecord(email);
        UserLevel level = levelService.requireAccessibleLevel(email, levelNumber);
        if (level.getQuestion() == null) {
            throw new InvalidRequestException("Level " + levelNumber + " has no associated question yet");
        }
        if (request == null || request.getSourceCode() == null || request.getSourceCode().isBlank()) {
            throw new InvalidRequestException("sourceCode is required");
        }
        int languageId = languageService.validateSupportedLanguageId(request.getLanguageId());
        double timeLimit = request.getTimeLimitSeconds() == null || request.getTimeLimitSeconds() <= 0
            ? DEFAULT_TIME_LIMIT_SECONDS : Math.min(request.getTimeLimitSeconds(), MAX_TIME_LIMIT_SECONDS);
        int memoryKb = request.getMemoryLimitMb() == null || request.getMemoryLimitMb() <= 0
            ? DEFAULT_MEMORY_LIMIT_KB : Math.min(request.getMemoryLimitMb(), MAX_MEMORY_LIMIT_MB) * 1024;
        Judge0SubmissionResponse result = judge0Service.executeOnce(
            request.getSourceCode(), languageId, request.getInput(), timeLimit, memoryKb);
        return ApiResponse.success(CodeExecutionResponse.builder()
            .token(result.getToken())
            .stdout(result.getStdout())
            .stderr(result.getStderr())
            .compileOutput(result.getCompileOutput())
            .statusId(result.getStatus() == null ? null : result.getStatus().getId())
            .status(result.getStatus() == null ? null : result.getStatus().getDescription())
            .time(result.getTime())
            .memory(result.getMemory())
            .languageId(result.getLanguageId() != null ? result.getLanguageId() : languageId)
            .message(result.getMessage())
            .build());
    }

    /**
     * Submit a solution for the level's assigned question. Uses the real
     * asynchronous Judge0 submission pipeline; the level completes only after
     * the evaluated verdict is ACCEPTED.
     */
    @PostMapping("/{levelNumber}/submit")
    public ApiResponse<SubmissionDTO> submitLevelSolution(@PathVariable("levelNumber") Integer levelNumber,
                                                          @RequestBody SubmitSolutionRequest request,
                                                          Authentication authentication) {
        if (request == null || request.getSourceCode() == null || request.getSourceCode().isBlank()) {
            throw new InvalidRequestException("sourceCode is required");
        }
        String email = authentication.getName();
        rateLimiter.checkAndRecord(email);
        UserLevel level = levelService.requireAccessibleLevel(email, levelNumber);
        if (level.getQuestion() == null) {
            throw new InvalidRequestException("Level " + levelNumber + " has no associated question yet");
        }
        var language = languageService.requireSupportedLanguage(request.getLanguageId(), request.getProgrammingLanguage());
        SubmissionRequest submissionRequest = SubmissionRequest.builder()
            .problemId(level.getQuestion().getId())
            .sourceCode(request.getSourceCode())
            .programmingLanguage(language.canonicalName())
            .build();
        return ApiResponse.success(submissionService.submit(email, submissionRequest));
    }

    @GetMapping("/{levelNumber}/result")
    public ApiResponse<LevelResultDTO> getLevelResult(@PathVariable("levelNumber") Integer levelNumber,
                                                      Authentication authentication) {
        LevelDetailDTO detail = levelService.getDetail(authentication.getName(), levelNumber);
        LevelResultDTO result = new LevelResultDTO();
        result.setLevelNumber(detail.getLevelNumber());
        result.setStatus(detail.getStatus() == null ? null
            : DuelCode_backend.Enum.LevelStatus.valueOf(detail.getStatus().name()));
        result.setDifficulty(detail.getDifficulty());
        result.setQuestionId(detail.getQuestionId());
        result.setScore(detail.getScore());
        result.setXpEarned(detail.getXpEarned());
        result.setCompletedAt(detail.getCompletedAt());
        return ApiResponse.success(result);
    }
}
