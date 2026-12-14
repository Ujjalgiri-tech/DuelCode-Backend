package DuelCode_backend.controller;

import DuelCode_backend.common.ApiResponse;
import DuelCode_backend.dto.*;
import DuelCode_backend.service.AdaptiveLearningService;
import DuelCode_backend.service.SubmissionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Adaptive learning API. All user-specific endpoints resolve the user from
 * the JWT Authentication (ownership enforced); recommendations come from
 * the deterministic AdaptiveLearningService over real Judge0 submissions.
 */
@RequestMapping("/api/learning")
@RestController
@RequiredArgsConstructor
public class LearningController {

    private final AdaptiveLearningService learningService;
    private final SubmissionService submissionService;

    /** Current user's skill profile (created/recomputed from real submissions). */
    @GetMapping("/profile")
    public ApiResponse<LearningProfileDTO> profile(Authentication authentication) {
        return ApiResponse.success(learningService.getProfile(authentication.getName()));
    }

    /** Start (or resume) the initial assessment; returns the first/next question. */
    @PostMapping("/assessment/start")
    public ApiResponse<AssessmentStartDTO> startAssessment(Authentication authentication) {
        return ApiResponse.success(learningService.startAssessment(authentication.getName()));
    }

    /** Current assessment question (generates the next one when the previous was attempted). */
    @GetMapping("/assessment/next")
    public ApiResponse<RecommendationDTO> nextAssessment(Authentication authentication) {
        return ApiResponse.success(learningService.nextRecommendation(authentication.getName()));
    }

    /**
     * Submit an assessment answer. Delegates to the normal submission
     * pipeline (real Judge0 evaluation, async) — identical contract to
     * POST /api/submissions; poll GET /api/submissions/{id} for the verdict.
     */
    @PostMapping("/assessment/submit")
    public ApiResponse<SubmissionDTO> submitAssessment(Authentication authentication,
                                                     @Valid @RequestBody SubmissionRequest request) {
        return ApiResponse.success(submissionService.submit(authentication.getName(), request));
    }

    /** Next recommended question (assessment-aware while an assessment is active). */
    @GetMapping("/recommendation/next")
    public ApiResponse<RecommendationDTO> nextRecommendation(Authentication authentication) {
        return ApiResponse.success(learningService.nextRecommendation(authentication.getName()));
    }

    /** Feedback on a recommendation: SKIP dismisses it and serves the next one. */
    @PostMapping("/recommendation/feedback")
    public ApiResponse<RecommendationDTO> feedback(Authentication authentication,
                                                   @Valid @RequestBody RecommendationFeedbackRequest request) {
        return ApiResponse.success(
            learningService.skipRecommendation(authentication.getName(), request.getRecommendationId()));
    }

    /** Full analytics for My Progress / Dashboard. Real data only; empty states for new users. */
    @GetMapping("/progress")
    public ApiResponse<ProgressDTO> progress(Authentication authentication) {
        return ApiResponse.success(learningService.getProgress(authentication.getName()));
    }

    /** Per-topic (module) skill rows for all 15 topics, zero-filled when untouched. */
    @GetMapping("/topics")
    public ApiResponse<List<TopicSkillDTO>> topics(Authentication authentication) {
        return ApiResponse.success(learningService.getTopics(authentication.getName()));
    }

    /** Recent recorded learning attempts (Judge0-verified), newest first. */
    @GetMapping("/history")
    public ApiResponse<List<LearningAttemptDTO>> history(Authentication authentication,
                                                         @RequestParam(defaultValue = "20") int limit) {
        return ApiResponse.success(learningService.getHistory(authentication.getName(), limit));
    }

    /** Active session summary, if any. */
    @GetMapping("/session")
    public ApiResponse<LearningSessionDTO> session(Authentication authentication) {
        return ApiResponse.success(learningService.getActiveSession(authentication.getName()));
    }

    /** Admin-only platform adaptive-learning overview (security-enforced). */
    @GetMapping("/admin/overview")
    public ApiResponse<AdminLearningOverviewDTO> adminOverview() {
        return ApiResponse.success(learningService.getAdminOverview());
    }
}
