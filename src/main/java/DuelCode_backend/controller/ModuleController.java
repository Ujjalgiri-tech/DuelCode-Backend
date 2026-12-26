package DuelCode_backend.controller;

import DuelCode_backend.common.ApiResponse;
import DuelCode_backend.dto.ModuleCardDTO;
import DuelCode_backend.dto.ModuleDetailDTO;
import DuelCode_backend.dto.ModuleRecommendationDTO;
import DuelCode_backend.dto.ModuleSessionDTO;
import DuelCode_backend.dto.NextQuestionRequest;
import DuelCode_backend.model.Module;
import DuelCode_backend.service.AdaptiveLearningService;
import DuelCode_backend.service.ModuleService;
import DuelCode_backend.service.SequentialLearningService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Module listing for the question library. Reads require authentication;
 * management is admin-only (see AdminController).
 */
@RequestMapping("/api/modules")
@RestController
@RequiredArgsConstructor
public class ModuleController {

    private final ModuleService moduleService;
    private final AdaptiveLearningService adaptiveLearningService;
    private final SequentialLearningService sequentialLearningService;

    @GetMapping
    public ApiResponse<List<Module>> list() {
        return ApiResponse.success(moduleService.listAll());
    }

    /** Module cards with real question counts and the signed-in user's progress. */
    @GetMapping("/overview")
    public ApiResponse<List<ModuleCardDTO>> overview(Authentication authentication) {
        return ApiResponse.success(moduleService.listCards(authentication.getName()));
    }

    /** Module detail: only this module's questions grouped Easy/Medium/Hard with solved flags. */
    @GetMapping("/{id}/questions")
    public ApiResponse<ModuleDetailDTO> questions(@PathVariable Long id, Authentication authentication) {
        return ApiResponse.success(moduleService.getModuleDetail(authentication.getName(), id));
    }

    /** Start or resume the backend-owned sequential learning session for this module. */
    @GetMapping("/{id}/session")
    public ApiResponse<ModuleSessionDTO> session(@PathVariable Long id, Authentication authentication) {
        return ApiResponse.success(sequentialLearningService.startOrResume(authentication.getName(), id));
    }

    /** Advance to the Python-selected next question (requires an official ACCEPTED submission). */
    @PostMapping("/{id}/session/next")
    public ApiResponse<ModuleSessionDTO> nextQuestion(@PathVariable Long id,
                                                      @RequestBody(required = false) NextQuestionRequest request,
                                                      Authentication authentication) {
        return ApiResponse.success(sequentialLearningService.nextQuestion(authentication.getName(), id, request));
    }

    /** Existing/active module-scoped adaptive recommendation (stable while PENDING). */
    @GetMapping("/{id}/recommendation")
    public ApiResponse<ModuleRecommendationDTO> recommendation(@PathVariable Long id,
                                                               @RequestParam(defaultValue = "false") boolean refresh,
                                                               Authentication authentication) {
        return ApiResponse.success(adaptiveLearningService.getModuleRecommendation(authentication.getName(), id, refresh));
    }

    /** Explicit Next Challenge request: asks the backend for the latest module recommendation. */
    @PostMapping("/{id}/recommendation/next")
    public ApiResponse<ModuleRecommendationDTO> nextChallenge(@PathVariable Long id,
                                                              Authentication authentication) {
        return ApiResponse.success(adaptiveLearningService.getModuleRecommendation(authentication.getName(), id, false));
    }

    @GetMapping("/{id}")
    public ApiResponse<Module> get(@PathVariable Long id) {
        return ApiResponse.success(moduleService.get(id));
    }
}
