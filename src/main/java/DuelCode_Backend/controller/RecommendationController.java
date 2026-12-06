package DuelCode_Backend.controller;

import DuelCode_Backend.common.ApiResponse;
import DuelCode_Backend.dto.ProblemDTO;
import DuelCode_Backend.service.RecommendationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

/**
 * Adaptive learning workflow. Returns a recommended next question based on
 * skill level, previous submissions, accepted/rejected answers, module-wise
 * performance, difficulty, repeated mistakes, and topics requiring improvement.
 * Transparent rule-based service; not marketed as a black-box AI model.
 */
@RequestMapping("/api/recommendations")
@RestController
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationService recommendationService;

    @GetMapping("/next")
    public ApiResponse<ProblemDTO> next(Authentication authentication) {
        Optional<ProblemDTO> rec = recommendationService.recommendNext(authentication.getName());
        return ApiResponse.success(rec.orElse(null));
    }
}
