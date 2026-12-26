package DuelCode_backend.repository;

import DuelCode_backend.model.ModuleLearningSession;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ModuleLearningSessionRepository extends JpaRepository<ModuleLearningSession, Long> {

    Optional<ModuleLearningSession> findByUserIdAndModuleId(Long userId, Long moduleId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from ModuleLearningSession s where s.user.id = :userId and s.module.id = :moduleId")
    Optional<ModuleLearningSession> findByUserIdAndModuleIdForUpdate(@Param("userId") Long userId,
                                                                     @Param("moduleId") Long moduleId);
}
