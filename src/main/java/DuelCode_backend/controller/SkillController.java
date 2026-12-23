package DuelCode_backend.controller;

import DuelCode_backend.common.ApiResponse;
import DuelCode_backend.dto.CodingPerformanceDTO;
import DuelCode_backend.dto.SkillOverviewDTO;
import DuelCode_backend.dto.SkillRatingDTO;
import DuelCode_backend.dto.SkillRecommendationDTO;
import DuelCode_backend.service.SkillEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Adaptive skill evaluation + analytics API. Identity always comes from the
 * authenticated JWT; users can only read their own evaluation.
 */
@RestController
@RequestMapping("/api/skills")
@RequiredArgsConstructor
public class SkillController {

    private final SkillEvaluationService skillService;

    /** Combined payload for the analytics dashboard. */
    @GetMapping({"", "/overview"})
    public ApiResponse<SkillOverviewDTO> overview(Authentication authentication) {
        return ApiResponse.success(skillService.overview(authentication.getName()));
    }

    /** Per-skill sliding-window ratings only. */
    @GetMapping("/profile")
    public ApiResponse<List<SkillRatingDTO>> skills(Authentication authentication) {
        return ApiResponse.success(skillService.getSkills(authentication.getName()));
    }

    /** Coding performance metrics only. */
    @GetMapping("/performance")
    public ApiResponse<CodingPerformanceDTO> performance(Authentication authentication) {
        return ApiResponse.success(skillService.getPerformance(authentication.getName()));
    }

    /** "Your Next Best Challenge" recommendations. */
    @GetMapping("/recommendations")
    public ApiResponse<List<SkillRecommendationDTO>> recommendations(Authentication authentication) {
        return ApiResponse.success(skillService.getRecommendations(authentication.getName()));
    }
}
