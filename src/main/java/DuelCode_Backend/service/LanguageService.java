package DuelCode_Backend.service;

import DuelCode_Backend.Enum.ProgrammingLanguage;
import DuelCode_Backend.dto.SupportedLanguageDTO;
import DuelCode_Backend.exception.InvalidRequestException;
import DuelCode_Backend.exception.Judge0Exception;
import DuelCode_Backend.judge0.client.Judge0Client;
import DuelCode_Backend.judge0.dto.Judge0Language;
import DuelCode_Backend.model.SupportedLanguage;
import DuelCode_Backend.repository.SupportedLanguageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Resolves canonical DuelCode languages to Judge0 numeric language IDs.
 *
 * <p>NO Judge0 language IDs are hardcoded. Metadata is fetched from the
 * configured Judge0 instance's {@code GET /languages} endpoint, cached in
 * memory (TTL) and persisted in {@code supported_languages}. Only languages
 * actually present on the Judge0 instance are reported as available.</p>
 */
@Service
public class LanguageService {

    private static final Logger log = LoggerFactory.getLogger(LanguageService.class);

    /** Canonical languages DuelCode integrates (subject to Judge0 availability). */
    public static final List<ProgrammingLanguage> SUPPORTED = List.of(
        ProgrammingLanguage.C,
        ProgrammingLanguage.CPP,
        ProgrammingLanguage.JAVA,
        ProgrammingLanguage.PYTHON,
        ProgrammingLanguage.JAVASCRIPT
    );

    private final Judge0Client judge0Client;
    private final SupportedLanguageRepository repository;
    private final long cacheTtlMs;

    private volatile List<Judge0Language> cachedLanguages = List.of();
    private volatile Map<ProgrammingLanguage, Integer> canonicalToJudge0Id = Map.of();
    private volatile long cachedAtMs = 0L;

    public LanguageService(Judge0Client judge0Client,
                           SupportedLanguageRepository repository,
                           @Value("${duelcode.language-cache-ttl-ms:600000}") long cacheTtlMs) {
        this.judge0Client = judge0Client;
        this.repository = repository;
        this.cacheTtlMs = cacheTtlMs;
    }

    /** Supported languages actually available on the Judge0 instance. */
    public List<SupportedLanguageDTO> getSupportedLanguages() {
        ensureFreshCache();
        List<SupportedLanguageDTO> out = new ArrayList<>();
        for (ProgrammingLanguage canon : SUPPORTED) {
            Integer id = canonicalToJudge0Id.get(canon);
            if (id == null) continue; // not available on this Judge0 instance
            String name = cachedLanguages.stream()
                .filter(l -> l.getId() != null && l.getId().equals(id))
                .map(Judge0Language::getName).findFirst().orElse(canon.getDisplayName());
            out.add(SupportedLanguageDTO.builder()
                .id(id).name(name).canonicalKey(canon.canonicalName()).available(true).build());
        }
        return out;
    }

    /** All languages reported by the Judge0 instance (non-archived). */
    public List<SupportedLanguageDTO> getAllJudge0Languages() {
        ensureFreshCache();
        return cachedLanguages.stream()
            .filter(l -> !Boolean.TRUE.equals(l.getIsArchived()))
            .map(l -> SupportedLanguageDTO.builder()
                .id(l.getId()).name(l.getName())
                .canonicalKey(canonicalFor(l.getName()).map(ProgrammingLanguage::canonicalName).orElse(null))
                .available(true).build())
            .toList();
    }

    /** Resolves canonical language -> Judge0 numeric id, fetching metadata if needed. */
    public int resolveJudge0LanguageId(ProgrammingLanguage language) {
        if (language == null) throw new InvalidRequestException("Language is required");
        ensureFreshCache();
        Integer id = canonicalToJudge0Id.get(language);
        if (id == null) {
            throw new Judge0Exception("Language " + language.canonicalName()
                + " is not available on the configured Judge0 instance");
        }
        return id;
    }

    public int resolveJudge0LanguageId(String canonicalOrName) {
        ProgrammingLanguage lang = toCanonical(canonicalOrName)
            .orElseThrow(() -> new InvalidRequestException("Unsupported programming language: " + canonicalOrName));
        return resolveJudge0LanguageId(lang);
    }

    /** Validates a caller-supplied Judge0 numeric language id against supported languages. */
    public int validateSupportedLanguageId(Integer judge0LanguageId) {
        if (judge0LanguageId == null) throw new InvalidRequestException("languageId is required");
        ensureFreshCache();
        boolean ok = canonicalToJudge0Id.values().contains(judge0LanguageId);
        if (!ok) {
            throw new InvalidRequestException("Unsupported languageId: " + judge0LanguageId
                + ". Supported language ids: " + canonicalToJudge0Id.values());
        }
        return judge0LanguageId;
    }

    /** Maps a Judge0 numeric id back to canonical language. */
    public Optional<ProgrammingLanguage> toCanonical(Integer judge0LanguageId) {
        if (judge0LanguageId == null) return Optional.empty();
        ensureFreshCache();
        return canonicalToJudge0Id.entrySet().stream()
            .filter(e -> e.getValue().equals(judge0LanguageId))
            .map(Map.Entry::getKey).findFirst();
    }

    /** Maps a canonical name / alias / Judge0 name to canonical language. */
    public Optional<ProgrammingLanguage> toCanonical(String name) {
        if (name == null || name.isBlank()) return Optional.empty();
        // 1) direct canonical/alias match
        Optional<ProgrammingLanguage> direct = ProgrammingLanguage.fromName(name);
        if (direct.isPresent()) return direct;
        // 2) match against known Judge0 names from the instance
        return canonicalFor(name);
    }

    /** Resolves canonical for a validated caller input (numeric id or name). */
    public ProgrammingLanguage requireSupportedLanguage(Integer languageId, String programmingLanguage) {
        if (languageId != null) {
            int validated = validateSupportedLanguageId(languageId);
            return toCanonical(validated)
                .orElseThrow(() -> new InvalidRequestException("Unsupported languageId: " + languageId));
        }
        if (programmingLanguage != null && !programmingLanguage.isBlank()) {
            ProgrammingLanguage lang = toCanonical(programmingLanguage)
                .orElseThrow(() -> new InvalidRequestException("Unsupported programming language: " + programmingLanguage));
            resolveJudge0LanguageId(lang); // ensure available
            return lang;
        }
        throw new InvalidRequestException("Either languageId or programmingLanguage is required");
    }

    /** Force a refresh from Judge0 and persist cache. */
    @Transactional
    public synchronized void refresh() {
        List<Judge0Language> languages = judge0Client.getLanguages();
        if (languages == null) languages = List.of();
        List<Judge0Language> active = languages.stream()
            .filter(l -> l.getId() != null && !Boolean.TRUE.equals(l.getIsArchived()))
            .toList();

        Map<ProgrammingLanguage, Integer> map = new EnumMap<>(ProgrammingLanguage.class);
        for (ProgrammingLanguage canon : SUPPORTED) {
            pickBest(active, canon).ifPresent(l -> map.put(canon, l.getId()));
        }

        this.cachedLanguages = active;
        this.canonicalToJudge0Id = map;
        this.cachedAtMs = System.currentTimeMillis();
        persist(active);
        log.info("Refreshed {} Judge0 languages; supported available: {}", active.size(), map);
    }

    private void ensureFreshCache() {
        if (cachedAtMs == 0 || (System.currentTimeMillis() - cachedAtMs) > cacheTtlMs) {
            try {
                refresh();
            } catch (Judge0Exception e) {
                if (cachedAtMs == 0) throw e; // no cached fallback available
                log.warn("Judge0 language refresh failed; using cached metadata: {}", e.getMessage());
            }
        }
    }

    private Optional<Judge0Language> pickBest(List<Judge0Language> languages, ProgrammingLanguage canon) {
        return languages.stream()
            .filter(l -> canonicalFor(l.getName()).map(c -> c == canon).orElse(false))
            .min(Comparator.comparingInt(l -> languagePreference(l.getName())));
    }

    /** Lower score = preferred (e.g. Python 3 over 2; GCC over Clang). */
    private int languagePreference(String name) {
        String n = name == null ? "" : name.toLowerCase(Locale.ROOT);
        int score = 0;
        if (n.contains("python 3") || n.contains("python (3")) score -= 10;
        if (n.contains("python 2") || n.contains("python (2")) score += 10;
        if (n.contains("gcc")) score -= 2;
        if (n.contains("clang")) score += 1;
        if (n.contains("openjdk")) score -= 2;
        if (n.contains("node")) score -= 1;
        return score;
    }

    public Optional<ProgrammingLanguage> canonicalFor(String judge0Name) {
        if (judge0Name == null) return Optional.empty();
        String n = judge0Name.trim().toLowerCase(Locale.ROOT);
        // C++ before C (prefix overlap)
        if (n.startsWith("c++")) return Optional.of(ProgrammingLanguage.CPP);
        // JavaScript before Java checks
        if (n.startsWith("javascript") || n.startsWith("node")) return Optional.of(ProgrammingLanguage.JAVASCRIPT);
        if (n.startsWith("python")) return Optional.of(ProgrammingLanguage.PYTHON);
        if (n.equals("java") || n.startsWith("java ") || n.startsWith("java(")) return Optional.of(ProgrammingLanguage.JAVA);
        if (n.equals("c") || n.startsWith("c ") || n.startsWith("c(")) return Optional.of(ProgrammingLanguage.C);
        return ProgrammingLanguage.fromName(judge0Name);
    }

    private void persist(List<Judge0Language> languages) {
        try {
            repository.deleteAll();
            LocalDateTime now = LocalDateTime.now();
            List<SupportedLanguage> rows = new ArrayList<>();
            for (Judge0Language l : languages) {
                rows.add(SupportedLanguage.builder()
                    .judge0Id(l.getId())
                    .name(l.getName() == null ? ("language-" + l.getId()) : l.getName())
                    .canonicalKey(canonicalFor(l.getName()).map(ProgrammingLanguage::canonicalName).orElse(null))
                    .active(true)
                    .source("JUDGE0")
                    .updatedAt(now)
                    .build());
            }
            repository.saveAll(rows);
        } catch (Exception e) {
            // Persistence of the cache is best-effort; runtime cache still works.
            log.warn("Could not persist supported_languages cache: {}", e.getMessage());
        }
    }
}
