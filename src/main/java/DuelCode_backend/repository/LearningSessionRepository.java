package DuelCode_backend.repository;

import DuelCode_backend.Enum.AssessmentType;
import DuelCode_backend.Enum.LearningSessionStatus;
import DuelCode_backend.model.LearningSession;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LearningSessionRepository extends JpaRepository<LearningSession, Long> {
    Optional<LearningSession> findFirstByUserIdAndSessionStatusOrderByStartedAtDesc(Long userId, LearningSessionStatus status);
    Optional<LearningSession> findByUserIdAndAssessmentTypeAndSessionStatus(Long userId, AssessmentType type, LearningSessionStatus status);
    List<LearningSession> findByUserIdOrderByStartedAtDesc(Long userId, Pageable pageable);
    boolean existsByUserIdAndAssessmentType(Long userId, AssessmentType type);
}
