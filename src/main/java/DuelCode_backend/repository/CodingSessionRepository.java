package DuelCode_backend.repository;

import DuelCode_backend.model.CodingSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CodingSessionRepository extends JpaRepository<CodingSession, Long> {

    Optional<CodingSession> findByUserIdAndProblemId(Long userId, Long problemId);

    List<CodingSession> findByUserId(Long userId);
}
