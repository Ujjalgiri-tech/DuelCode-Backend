package DuelCode_backend.repository;

import DuelCode_backend.model.UserLevel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserLevelRepository extends JpaRepository<UserLevel, Long> {

    /** Find level assignment by user and level number. */
    Optional<UserLevel> findByUserIdAndLevelNumber(Long userId, Integer levelNumber);

    /** Find all levels for a user. */
    List<UserLevel> findByUserIdOrderByLevelNumberAsc(Long userId);

    /** Check if user has completed a specific level. */
    boolean existsByUserIdAndLevelNumberAndLevelStatus(Long userId, Integer levelNumber, String status);

    /** Find completed levels for a user. */
    @Query("SELECT ul FROM UserLevel ul WHERE ul.user.id = :userId AND ul.levelStatus = 'COMPLETED' ORDER BY ul.levelNumber")
    List<UserLevel> findCompletedByUserId(@Param("userId") Long userId);

    /** Find available/unlocked levels for a user (level 1 or levels where previous is completed). */
    @Query("SELECT ul FROM UserLevel ul WHERE ul.user.id = :userId AND (ul.levelNumber = 1 OR ul.levelStatus IN ('AVAILABLE', 'COMPLETED', 'MASTERED')) ORDER BY ul.levelNumber")
    List<UserLevel> findAvailableLevels(@Param("userId") Long userId);

    /** Find the current/active level for a user. */
    @Query("SELECT ul FROM UserLevel ul WHERE ul.user.id = :userId AND ul.levelStatus = 'IN_PROGRESS' ORDER BY ul.levelNumber DESC LIMIT 1")
    UserLevel findActiveLevel(@Param("userId") Long userId);

    /** Find mastered levels. */
    @Query("SELECT ul FROM UserLevel ul WHERE ul.user.id = :userId AND ul.levelStatus = 'MASTERED' ORDER BY ul.levelNumber DESC")
    List<UserLevel> findMasteredLevels(@Param("userId") Long userId);
}