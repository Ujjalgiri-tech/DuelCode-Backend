package DuelCode_Backend.exception;

/**
 * Thrown when a user exceeds per-user execution rate limits.
 */
public class RateLimitException extends RuntimeException {
    public RateLimitException(String message) { super(message); }
}
