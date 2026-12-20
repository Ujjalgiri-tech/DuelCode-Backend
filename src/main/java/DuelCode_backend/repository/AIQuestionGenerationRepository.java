package DuelCode_backend.repository;

import DuelCode_backend.model.AIQuestionGeneration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface AIQuestionGenerationRepository extends JpaRepository<AIQuestionGeneration, Long> {

    /** Find generation by user and level. */
    @Query("SELECT aig FROM AIQuestionGeneration aig WHERE aig.user.id = :userId AND aig.level.id = :levelId")
    Optional<AIQuestionGeneration> findByUserIdAndLevelId(@Param("userId") Long userId, @Param("levelId") Long levelId);

    /** Find pending/validated generations for a user. */
    @Query("SELECT aig FROM AIQuestionGeneration aig WHERE aig.user.id = :userId ORDER BY aig.createdAt DESC")
    List<AIQuestionGeneration> findByUserIdOrderByCreatedAtDesc(@Param("userId") Long userId);

    /** Find rejected generations. */
    @Query("SELECT aig FROM AIQuestionGeneration aig WHERE aig.user.id = :userId AND aig.validationStatus = 'REJECTED' ORDER BY aig.createdAt DESC")
    List<AIQuestionGeneration> findRejectedByUserId(@Param("userId") Long userId);
}