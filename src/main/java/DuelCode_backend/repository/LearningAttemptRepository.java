package DuelCode_backend.repository;

import DuelCode_backend.model.LearningAttempt;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LearningAttemptRepository extends JpaRepository<LearningAttempt, Long> {
    Optional<LearningAttempt> findBySubmissionId(Long submissionId);
    boolean existsBySubmissionId(Long submissionId);
    List<LearningAttempt> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);
    List<LearningAttempt> findBySessionIdOrderByCreatedAtAsc(Long sessionId);
    long countByUserId(Long userId);
    long countBySessionId(Long sessionId);
}
