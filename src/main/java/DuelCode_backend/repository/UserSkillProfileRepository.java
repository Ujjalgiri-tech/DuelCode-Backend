package DuelCode_backend.repository;

import DuelCode_backend.model.UserSkillProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserSkillProfileRepository extends JpaRepository<UserSkillProfile, Long> {
    Optional<UserSkillProfile> findByUserId(Long userId);
    boolean existsByUserId(Long userId);
    long countByAssessmentCompleted(Boolean assessmentCompleted);
}
