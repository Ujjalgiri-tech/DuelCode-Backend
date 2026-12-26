package DuelCode_backend.repository;

import DuelCode_backend.Enum.RecommendationStatus;
import DuelCode_backend.model.QuestionRecommendation;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuestionRecommendationRepository extends JpaRepository<QuestionRecommendation, Long> {
    Optional<QuestionRecommendation> findByUserIdAndStatusOrderByCreatedAtDesc(Long userId, RecommendationStatus status);
    Optional<QuestionRecommendation> findTopByUserIdAndModuleIdIsNullAndStatusOrderByCreatedAtDesc(Long userId, RecommendationStatus status);
    List<QuestionRecommendation> findByUserIdAndModuleIdIsNullAndStatus(Long userId, RecommendationStatus status);
    Optional<QuestionRecommendation> findTopByUserIdAndModuleIdAndStatusOrderByCreatedAtDesc(Long userId, Long moduleId, RecommendationStatus status);
    List<QuestionRecommendation> findByUserIdAndModuleIdAndStatus(Long userId, Long moduleId, RecommendationStatus status);
    List<QuestionRecommendation> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);
    List<QuestionRecommendation> findByUserIdAndStatus(Long userId, RecommendationStatus status);
    List<QuestionRecommendation> findByUserIdAndProblemIdAndStatusOrderByCreatedAtDesc(Long userId, Long problemId, RecommendationStatus status);
    Optional<QuestionRecommendation> findByUserIdAndProblemIdAndStatus(Long userId, Long problemId, RecommendationStatus status);
    boolean existsByUserIdAndModuleIdAndProblemId(Long userId, Long moduleId, Long problemId);
    long countByUserIdAndStatus(Long userId, RecommendationStatus status);
    long countByStatus(RecommendationStatus status);
}
