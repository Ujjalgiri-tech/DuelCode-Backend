package DuelCode_Backend.controller;

import DuelCode_Backend.common.ApiResponse;
import DuelCode_Backend.dto.SubmissionDTO;
import DuelCode_Backend.dto.SubmissionRequest;
import DuelCode_Backend.service.SubmissionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RequestMapping("/api/submissions")
@RestController
@RequiredArgsConstructor
public class SubmissionController {

    private final SubmissionService submissionService;

    /** Submit source code. Async evaluation; returns PENDING submission. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<SubmissionDTO> submit(Authentication authentication, @Valid @RequestBody SubmissionRequest request) {
        return ApiResponse.success(HttpStatus.CREATED.value(),
            submissionService.submit(authentication.getName(), request), "Submission received");
    }

    /** Current user's submission history. */
    @GetMapping
    public ApiResponse<Page<SubmissionDTO>> history(Authentication authentication, Pageable pageable) {
        return ApiResponse.success(submissionService.getSubmissionHistory(authentication.getName(), pageable));
    }

    /** Current user's submission history (alias matching /api/submissions/history). */
    @GetMapping("/history")
    public ApiResponse<Page<SubmissionDTO>> historyAlias(Authentication authentication, Pageable pageable) {
        return ApiResponse.success(submissionService.getSubmissionHistory(authentication.getName(), pageable));
    }

    /** Current user's accepted submissions (solved questions). */
    @GetMapping("/solved")
    public ApiResponse<java.util.List<SubmissionDTO>> solved(Authentication authentication) {
        return ApiResponse.success(submissionService.getSolved(authentication.getName()));
    }

    /** Submission details. Owner or admin. */
    @GetMapping("/{id}")
    public ApiResponse<SubmissionDTO> getById(@PathVariable Long id, Authentication authentication) {
        return ApiResponse.success(
            submissionService.getSubmission(id, authentication.getName(), isAdmin(authentication)));
    }

    /** A user's submissions. Owner or admin. */
    @GetMapping("/user/{userId}")
    public ApiResponse<Page<SubmissionDTO>> getUserSubmissions(@PathVariable Long userId,
                                                               Authentication authentication,
                                                               Pageable pageable) {
        return ApiResponse.success(
            submissionService.getUserSubmissions(userId, pageable, isAdmin(authentication), authentication.getName()));
    }

    /** Admin: all submissions for a problem. */
    @GetMapping("/problem/{problemId}")
    public ApiResponse<Page<SubmissionDTO>> getProblemSubmissions(@PathVariable Long problemId,
                                                                  Authentication authentication,
                                                                  Pageable pageable) {
        return ApiResponse.success(submissionService.getProblemSubmissions(problemId, pageable, isAdmin(authentication)));
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
}
