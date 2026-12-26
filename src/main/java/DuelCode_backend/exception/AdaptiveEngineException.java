package DuelCode_backend.exception;

/** Raised when the Python adaptive-learning engine is unavailable or returns invalid output. */
public class AdaptiveEngineException extends RuntimeException {
    public AdaptiveEngineException(String message) {
        super(message);
    }

    public AdaptiveEngineException(String message, Throwable cause) {
        super(message, cause);
    }
}
