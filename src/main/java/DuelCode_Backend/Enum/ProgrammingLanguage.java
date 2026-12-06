package DuelCode_Backend.Enum;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * Supported programming languages with Judge0 CE numeric language ids.
 * Judge0 language IDs are configurable conceptually; these are the Judge0 CE
 * defaults. Language matching is case-insensitive with common aliases.
 */
public enum ProgrammingLanguage {
    C(50, "C", "c"),
    CPP(54, "C++", "cpp", "c++", "cxx"),
    JAVA(62, "Java", "java"),
    PYTHON(71, "Python", "python", "py", "python3"),
    JAVASCRIPT(63, "JavaScript", "javascript", "js", "node"),
    TYPESCRIPT(74, "TypeScript", "typescript", "ts"),
    CSHARP(51, "C#", "csharp", "c#", "cs"),
    GO(60, "Go", "go", "golang"),
    RUST(73, "Rust", "rust", "rs"),
    KOTLIN(78, "Kotlin", "kotlin", "kt"),
    SWIFT(83, "Swift", "swift"),
    RUBY(72, "Ruby", "ruby", "rb"),
    PHP(68, "PHP", "php");

    private final int judge0Id;
    private final String displayName;
    private final String[] aliases;

    ProgrammingLanguage(int judge0Id, String displayName, String... aliases) {
        this.judge0Id = judge0Id;
        this.displayName = displayName;
        this.aliases = aliases;
    }

    public int getJudge0Id() { return judge0Id; }
    public String getDisplayName() { return displayName; }

    public boolean matches(String input) {
        if (input == null) return false;
        String norm = input.trim().toLowerCase(Locale.ROOT);
        if (norm.equals(name().toLowerCase(Locale.ROOT))) return true;
        if (norm.equals(displayName.toLowerCase(Locale.ROOT))) return true;
        return Arrays.stream(aliases).anyMatch(a -> a.toLowerCase(Locale.ROOT).equals(norm));
    }

    public static Optional<ProgrammingLanguage> fromName(String input) {
        return Arrays.stream(values()).filter(l -> l.matches(input)).findFirst();
    }

    public String canonicalName() {
        return name();
    }
}
