package DuelCode_backend.repository;

import DuelCode_backend.model.SupportedLanguage;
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
