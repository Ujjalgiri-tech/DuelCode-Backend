package DuelCode_Backend.controller;

import DuelCode_Backend.common.ApiResponse;
import DuelCode_Backend.dto.CodeExecutionRequest;
import DuelCode_Backend.dto.CodeExecutionResponse;
import DuelCode_Backend.dto.SubmissionDTO;
import DuelCode_Backend.dto.SubmitSolutionRequest;
import DuelCode_Backend.judge0.dto.Judge0SubmissionResponse;
import DuelCode_Backend.judge0.service.Judge0Service;
import DuelCode_Backend.service.ExecutionRateLimiter;
import DuelCode_Backend.service.LanguageService;
import DuelCode_Backend.service.SubmissionService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Code execution API. ALL execution goes through Judge0 on the backend; no
 * source is ever executed on this server. Judge0 credentials stay backend-only.
 * Submitted code is untrusted; sandboxed by Judge0; CPU/memory limited;
 * per-user rate limited; requires authentication.
 */
@RestController
@RequestMapping("/api/code")
public class CodeExecutionController {

    /** Clamp request-specified limits to safe maxima. */
    private static final double MAX_TIME_LIMIT_SECONDS = 30.0;
    private static final int MAX_MEMORY_LIMIT_MB = 1024;
    private static final double DEFAULT_TIME_LIMIT_SECONDS = 5.0;
    private static final int DEFAULT_MEMORY_LIMIT_KB = 256 * 1024;

    private final Judge0Service judge0Service;
    private final LanguageService languageService;
    private final SubmissionService submissionService;
    private final ExecutionRateLimiter rateLimiter;

    public CodeExecutionController(Judge0Service judge0Service,
                                   LanguageService languageService,
                                   SubmissionService submissionService,
                                   ExecutionRateLimiter rateLimiter) {
        this.judge0Service = judge0Service;
        this.languageService = languageService;
        this.submissionService = submissionService;
        this.rateLimiter = rateLimiter;
    }

    /**
     * Run Code: execute source against CUSTOM INPUT only. Does NOT reveal or
     * run hidden question test cases. Returns actual Judge0 result.
     */
    @PostMapping("/run")
    public ApiResponse<CodeExecutionResponse> run(@Valid @RequestBody CodeExecutionRequest request,
                                                  Authentication authentication) {
        rateLimiter.checkAndRecord(userKey(authentication));
        int languageId = languageService.validateSupportedLanguageId(request.getLanguageId());

        double timeLimit = clampTime(request.getTimeLimitSeconds());
        int memoryKb = clampMemoryKb(request.getMemoryLimitMb());

        Judge0SubmissionResponse result = judge0Service.executeOnce(
            request.getSourceCode(), languageId, request.getInput(), timeLimit, memoryKb);

        return ApiResponse.success(toResponse(result, languageId));
    }

    /**
     * Submit Solution: validate question + language; run against ALL visible +
     * hidden test cases; return final verdict + passed/total; store history.
     * Hidden test inputs/expected outputs are NEVER returned.
     */
    @PostMapping("/submit")
    public ApiResponse<SubmissionDTO> submit(@Valid @RequestBody SubmitSolutionRequest request,
                                             Authentication authentication) {
        rateLimiter.checkAndRecord(userKey(authentication));
        String email = authentication == null ? null : authentication.getName();
        return ApiResponse.success(submissionService.submitSolution(email, request));
    }

    private CodeExecutionResponse toResponse(Judge0SubmissionResponse r, Integer languageId) {
        return CodeExecutionResponse.builder()
            .token(r.getToken())
            .stdout(r.getStdout())
            .stderr(r.getStderr())
            .compileOutput(r.getCompileOutput())
            .statusId(r.getStatus() == null ? null : r.getStatus().getId())
            .status(r.getStatus() == null ? null : r.getStatus().getDescription())
            .time(r.getTime())
            .memory(r.getMemory())
            .languageId(r.getLanguageId() != null ? r.getLanguageId() : languageId)
            .message(r.getMessage())
            .build();
    }

    private double clampTime(Double requested) {
        if (requested == null || requested <= 0) return DEFAULT_TIME_LIMIT_SECONDS;
        return Math.min(requested, MAX_TIME_LIMIT_SECONDS);
    }

    private int clampMemoryKb(Integer memoryLimitMb) {
        if (memoryLimitMb == null || memoryLimitMb <= 0) return DEFAULT_MEMORY_LIMIT_KB;
        int mb = Math.min(memoryLimitMb, MAX_MEMORY_LIMIT_MB);
        return mb * 1024;
    }

    private String userKey(Authentication authentication) {
        return authentication == null ? "anonymous" : authentication.getName();
    }
}
