package DuelCode_Backend.Enum;

/**
 * Lifecycle status of a submission's execution pipeline (separate from verdict).
 */
public enum ExecutionStatus {
    PENDING,      // saved, not yet sent to Judge0
    PROCESSING,   // being evaluated by Judge0
    COMPLETED,    // evaluation finished; see verdict
    FAILED,       // evaluation could not complete (e.g. Judge0 unreachable)
    INTERNAL_ERROR
}
