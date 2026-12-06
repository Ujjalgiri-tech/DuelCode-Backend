package DuelCode_Backend.Enum;

/**
 * Contest lifecycle status. Registration/participation checks use the
 * start/end times plus this flag.
 */
public enum ContestStatus {
    UPCOMING,   // scheduled, not started
    RUNNING,    // active; participation allowed
    ENDED,      // finished
    CANCELLED   // admin-cancelled
}
