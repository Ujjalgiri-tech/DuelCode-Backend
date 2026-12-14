package DuelCode_backend.service;

import DuelCode_backend.dto.ProblemDTO;
import DuelCode_backend.model.Problem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Legacy-facing next-question service.
 *
 * Preserves the original contract (GET /api/recommendations/next ->
 * ProblemDTO) while delegating all decision-making to the adaptive learning
 * engine (AdaptiveLearningService), which persists a QuestionRecommendation
 * with a transparent, data-derived reason. Kept as a thin adapter so no
 * existing client breaks; new clients should use /api/learning/**.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RecommendationService {

    private final AdaptiveLearningService adaptiveLearningService;

    @Transactional
    public Optional<ProblemDTO> recommendNext(String userEmail) {
        if (userEmail == null) return Optional.empty();
        return adaptiveLearningService.nextProblem(userEmail).map(ProblemDTO::from);
    }
}
