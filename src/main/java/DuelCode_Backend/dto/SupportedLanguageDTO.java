package DuelCode_Backend.dto;

import DuelCode_Backend.model.SupportedLanguage;
import lombok.Builder;

/**
 * Public language metadata. Never contains Judge0 credentials.
 *
 * @param id Judge0 numeric language id (use this as {@code languageId})
 * @param name Judge0 display name
 * @param canonicalKey DuelCode canonical key (C, CPP, JAVA, PYTHON, JAVASCRIPT) or null
 */
@Builder
public record SupportedLanguageDTO(
    Integer id,
    String name,
    String canonicalKey,
    boolean available
) {
    public static SupportedLanguageDTO from(SupportedLanguage l) {
        return SupportedLanguageDTO.builder()
            .id(l.getJudge0Id())
            .name(l.getName())
            .canonicalKey(l.getCanonicalKey())
            .available(Boolean.TRUE.equals(l.getActive()))
            .build();
    }
}
