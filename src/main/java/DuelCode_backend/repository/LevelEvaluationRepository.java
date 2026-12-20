package DuelCode_backend.repository;

import DuelCode_backend.model.LevelEvaluation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface LevelEvaluationRepository extends JpaRepository<LevelEvaluation, Long> {

    /** Find evaluation by user and level. */
    @Query("SELECT le FROM LevelEvaluation le WHERE le.user.id = :userId AND le.level.id = :levelId")
    Optional<LevelEvaluation> findByUserIdAndLevelId(@Param("userId") Long userId, @Param("levelId") Long levelId);

    /** Find latest evaluation for a user's level. */
    @Query("SELECT le FROM LevelEvaluation le WHERE le.user.id = :userId ORDER BY le.level.levelNumber DESC, le.evaluatedAt DESC")
    List<LevelEvaluation> findLatestByUserId(@Param("userId") Long userId);

    /** Find evaluations for a specific level across all users (admin). */
    @Query("SELECT le FROM LevelEvaluation le WHERE le.level.levelNumber = :levelNumber")
    List<LevelEvaluation> findByLevelNumber(@Param("levelNumber") Integer levelNumber);
}