package DuelCode_backend.controller;

import DuelCode_backend.common.ApiResponse;
import DuelCode_backend.dto.CodeRunRequest;
import DuelCode_backend.dto.CodeRunResponse;
import DuelCode_backend.dto.CodeSubmitRequest;
import DuelCode_backend.dto.CodeSubmitResponse;
import DuelCode_backend.dto.CodingSessionDTO;
import DuelCode_backend.dto.CodingSessionRequest;
import DuelCode_backend.dto.PageResponse;
import DuelCode_backend.dto.DebugSuggestionRequest;
import DuelCode_backend.dto.DebugSuggestionResponse;
import DuelCode_backend.dto.SubmissionDTO;
import DuelCode_backend.service.DebugSuggestionService;
import DuelCode_backend.service.CodeExecutionService;
import DuelCode_backend.service.CodeSubmissionService;
import DuelCode_backend.service.CodingSessionService;
import DuelCode_backend.service.ExecutionRateLimiter;
import DuelCode_backend.service.SequentialLearningService;
import DuelCode_backend.service.SubmissionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Code execution API backed by OnlineCompiler.io.
 *
 * <ul>
 *   <li>POST /api/code/run - run against custom input only (never hidden tests)</li>
 *   <li>POST /api/code/submit - judge against database test cases, save result</li>
 *   <li>GET  /api/code/languages - executable languages + configured compilers</li>
 *   <li>GET  /api/code/submissions/{id} - owner/admin submission detail</li>
 *   <li>GET  /api/code/problems/{problemId}/submissions - own history for a problem</li>
 *   <li>GET/POST /api/code/sessions - coding timer persistence</li>
 * </ul>
 *
 * All endpoints require authentication (Spring Security) and run/submit are
 * per-user rate limited. Source code is never executed on this server and the
 * provider API key never leaves the backend.
 */
@RestController
@RequestMapping("/api/code")
public class CodeExecutionController {

    private final CodeExecutionService executionService;
    private final CodeSubmissionService submissionService;
    private final CodingSessionService sessionService;
    private final SubmissionService legacySubmissionService;
    private final ExecutionRateLimiter rateLimiter;
    private final DebugSuggestionService debugSuggestionService;
    private final SequentialLearningService sequentialLearningService;

    public CodeExecutionController(CodeExecutionService executionService,
                                   CodeSubmissionService submissionService,
                                   CodingSessionService sessionService,
                                   SubmissionService legacySubmissionService,
                                   ExecutionRateLimiter rateLimiter,
                                   DebugSuggestionService debugSuggestionService,
                                   SequentialLearningService sequentialLearningService) {
        this.debugSuggestionService = debugSuggestionService;
        this.sequentialLearningService = sequentialLearningService;
        this.executionService = executionService;
        this.submissionService = submissionService;
        this.sessionService = sessionService;
        this.legacySubmissionService = legacySubmissionService;
        this.rateLimiter = rateLimiter;
    }

    /** Supported languages for the code workspace (OnlineCompiler-backed). */
    @GetMapping("/languages")
    public ApiResponse<List<Map<String, Object>>> languages() {
        return ApiResponse.success(executionService.availableLanguages());
    }

    /** Run code with custom input only. Does not judge hidden tests. */
    @PostMapping("/run")
    public ApiResponse<CodeRunResponse> run(@RequestBody CodeRunRequest request,
                                            Authentication authentication) {
        rateLimiter.checkAndRecord(userKey(authentication));
        CodeRunResponse response = executionService.run(request);
        sequentialLearningService.verifyRunOutput(userKey(authentication), request, response);
        return ApiResponse.success(response);
    }

    /**
     * Guest run for the public Level 1 preview. Custom input only; never judges
     * hidden tests and never records a submission, progress or XP. Per-IP rate
     * limited with the same execution limiter. Official submit stays protected.
     */
    @PostMapping("/guest/run")
    public ApiResponse<CodeRunResponse> guestRun(@RequestBody CodeRunRequest request,
                                                 HttpServletRequest httpRequest) {
        rateLimiter.checkAndRecord("guest:" + clientKey(httpRequest));
        return ApiResponse.success(executionService.run(request));
    }

    /** Optional debugging suggestions for the authenticated user's own code/diagnostics. */
    @PostMapping("/debug")
    public ApiResponse<DebugSuggestionResponse> debug(@RequestBody @Valid DebugSuggestionRequest request,
                                                      Authentication authentication) {
        rateLimiter.checkAndRecord(userKey(authentication));
        return ApiResponse.success(debugSuggestionService.suggest(request));
    }

    /** Guest debugging for the public Level 1 preview: custom input/output only, never hidden tests. */
    @PostMapping("/guest/debug")
    public ApiResponse<DebugSuggestionResponse> guestDebug(@RequestBody @Valid DebugSuggestionRequest request,
                                                           HttpServletRequest httpRequest) {
        rateLimiter.checkAndRecord("guest:" + clientKey(httpRequest));
        return ApiResponse.success(debugSuggestionService.suggest(request));
    }

    /** Submit code: judge against the problem's database test cases. */
    @PostMapping("/submit")
    public ApiResponse<CodeSubmitResponse> submit(@RequestBody CodeSubmitRequest request,
                                                  Authentication authentication) {
        rateLimiter.checkAndRecord(userKey(authentication));
        return ApiResponse.success(submissionService.submit(userKey(authentication), request));
    }

    /** Submission detail. Owner or admin only. */
    @GetMapping("/submissions/{submissionId}")
    public ApiResponse<SubmissionDTO> getSubmission(@PathVariable Long submissionId,
                                                    Authentication authentication) {
        boolean admin = authentication != null && authentication.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return ApiResponse.success(legacySubmissionService.getSubmission(
            submissionId, userKey(authentication), admin));
    }

    /** Current user's submissions for one problem (paginated). */
    @GetMapping("/problems/{problemId}/submissions")
    public ApiResponse<PageResponse<SubmissionDTO>> problemSubmissions(@PathVariable Long problemId,
                                                                      Authentication authentication,
                                                                      Pageable pageable) {
        return ApiResponse.success(PageResponse.from(
            submissionService.getProblemSubmissions(userKey(authentication), problemId, pageable)));
    }

    /** Load the saved coding timer session for a problem (or null). */
    @GetMapping("/sessions/{problemId}")
    public ApiResponse<CodingSessionDTO> getSession(@PathVariable Long problemId,
                                                    Authentication authentication) {
        return ApiResponse.success(sessionService.getSession(userKey(authentication), problemId));
    }

    /** Sync the coding timer session (one row per user+problem). */
    @PostMapping("/sessions/sync")
    public ApiResponse<CodingSessionDTO> syncSession(@Valid @RequestBody CodingSessionRequest request,
                                                     Authentication authentication) {
        return ApiResponse.success(sessionService.sync(userKey(authentication), request));
    }

    private String userKey(Authentication authentication) {
        return authentication == null ? "anonymous" : authentication.getName();
    }

    private String clientKey(HttpServletRequest request) {
        if (request == null) return "unknown";
        String ip = request.getRemoteAddr();
        return (ip == null || ip.isBlank()) ? "unknown" : ip;
    }
}
