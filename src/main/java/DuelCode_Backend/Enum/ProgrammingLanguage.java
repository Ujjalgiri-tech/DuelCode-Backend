package DuelCode_Backend.Enum;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * Canonical supported programming languages.
 *
 * <p>IMPORTANT: No Judge0 numeric language IDs are hardcoded here. Judge0
 * language IDs are discovered at runtime from the configured Judge0 instance's
 * {@code GET /languages} endpoint by {@code LanguageService}; this enum only
 * carries the canonical name + matching aliases used to map Judge0's language
 * names back to our canonical languages.</p>
 */
public enum ProgrammingLanguage {
    C("C", "c", "gcc", "clang"),
    CPP("C++", "cpp", "c++", "cxx", "cplusplus"),
    JAVA("Java", "java"),
    PYTHON("Python 3", "python", "python3", "py"),
    JAVASCRIPT("JavaScript", "javascript", "js", "node", "nodejs");

    private final String displayName;
    private final String[] aliases;

    ProgrammingLanguage(String displayName, String... aliases) {
        this.displayName = displayName;
        this.aliases = aliases;
    }

    public String getDisplayName() { return displayName; }

    public boolean matches(String input) {
        if (input == null) return false;
        String norm = normalize(input);
        if (norm.equals(name().toLowerCase(Locale.ROOT))) return true;
        if (norm.equals(normalize(displayName))) return true;
        return Arrays.stream(aliases).anyMatch(a -> normalize(a).equals(norm));
    }

    public static Optional<ProgrammingLanguage> fromName(String input) {
        return Arrays.stream(values()).filter(l -> l.matches(input)).findFirst();
    }

    /** Canonical persisted name, e.g. CPP / JAVA / PYTHON. */
    public String canonicalName() {
        return name();
    }

    /** Normalizes names for matching: lowercase, collapse spaces, drop version noise. */
    private static String normalize(String s) {
        return s.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
