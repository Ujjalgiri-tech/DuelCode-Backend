package DuelCode_Backend.repository;

import DuelCode_Backend.model.SupportedLanguage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SupportedLanguageRepository extends JpaRepository<SupportedLanguage, Long> {

    Optional<SupportedLanguage> findByJudge0Id(Integer judge0Id);

    List<SupportedLanguage> findByActiveTrue();

    List<SupportedLanguage> findByCanonicalKey(String canonicalKey);
}
