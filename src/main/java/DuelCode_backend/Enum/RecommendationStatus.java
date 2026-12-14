package DuelCode_backend.Enum;

/** Lifecycle of a persisted QuestionRecommendation. */
public enum RecommendationStatus {
    /** Generated and awaiting the user. At most one PENDING per user. */
    PENDING,
    /** Superseded by a newer recommendation before being attempted. */
    SUPERSEDED,
    /** User explicitly skipped it (feedback action SKIP). */
    SKIPPED,
    /** User submitted at least once against the recommended problem. */
    ATTEMPTED,
    /** User solved the recommended problem. */
    COMPLETED
}
