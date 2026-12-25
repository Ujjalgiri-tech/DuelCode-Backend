package DuelCode_backend.exception;

/** Conflict with an existing resource (HTTP 409), e.g. duplicate email or username. */
public class ConflictException extends RuntimeException {

    private final String errorCode;
    private final String field;

    public ConflictException(String message, String errorCode, String field) {
        super(message);
        this.errorCode = errorCode == null ? "CONFLICT" : errorCode;
        this.field = field;
    }

    public static ConflictException field(String field, String message, String errorCode) {
        return new ConflictException(message, errorCode, field);
    }

    public String getErrorCode() { return errorCode; }
    public String getField() { return field; }
}
