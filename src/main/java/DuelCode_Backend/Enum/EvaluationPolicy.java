package DuelCode_Backend.Enum;

/**
 * Controls test-case evaluation behavior during submission judging.
 */
public enum EvaluationPolicy {
    /** Stop at the first failing test case (short-circuit). */
    STOP_ON_FIRST_FAILURE,
    /** Execute every test case and report aggregate passed/failed counts. */
    RUN_ALL_TESTS
}
