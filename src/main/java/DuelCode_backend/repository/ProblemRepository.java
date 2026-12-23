package DuelCode_backend.repository;

import DuelCode_backend.Enum.Difficulty;
import DuelCode_backend.model.Problem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProblemRepository extends JpaRepository<Problem, Long>, JpaSpecificationExecutor<Problem> {

    Page<Problem> findByDifficulty(Difficulty difficulty, Pageable pageable);

    Page<Problem> findByTitleContainingIgnoreCase(String title, Pageable pageable);

    Page<Problem> findByDifficultyAndTitleContainingIgnoreCase(Difficulty difficulty, String title, Pageable pageable);

    Page<Problem> findByModuleId(Long moduleId, Pageable pageable);

    Page<Problem> findByModuleIdAndDifficulty(Long moduleId, Difficulty difficulty, Pageable pageable);

    Optional<Problem> findBySlug(String slug);

    Optional<Problem> findBySlugIgnoreCase(String slug);

    boolean existsBySlug(String slug);

    boolean existsByTitleIgnoreCase(String title);

    long countByModuleId(Long moduleId);

    List<Problem> findByModuleId(Long moduleId);

    List<Problem> findByActiveTrue();

    Optional<Problem> findFirstByActiveTrueAndDifficultyOrderByIdAsc(Difficulty difficulty);

    Optional<Problem> findFirstByActiveTrueOrderByIdAsc();
}
