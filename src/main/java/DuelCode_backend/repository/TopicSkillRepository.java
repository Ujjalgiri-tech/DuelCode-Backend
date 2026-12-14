package DuelCode_backend.repository;

import DuelCode_backend.model.TopicSkill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TopicSkillRepository extends JpaRepository<TopicSkill, Long> {
    Optional<TopicSkill> findByUserIdAndModuleId(Long userId, Long moduleId);
    List<TopicSkill> findByUserIdOrderBySkillScoreAsc(Long userId);
    List<TopicSkill> findByUserId(Long userId);
    void deleteByUserId(Long userId);
}
