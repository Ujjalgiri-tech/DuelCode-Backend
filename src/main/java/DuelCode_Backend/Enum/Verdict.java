package DuelCode_Backend.Enum;

/**
 * Final verdict for a code submission. Mirrors the outcomes surfaced to users.
 */
public enum Verdict {
    ACCEPTED,
    WRONG_ANSWER,
    TIME_LIMIT_EXCEEDED,
    MEMORY_LIMIT_EXCEEDED,
    RUNTIME_ERROR,
    COMPILATION_ERROR,
    PENDING,
    INTERNAL_ERROR
}
