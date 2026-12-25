package DuelCode_backend.exception;

/** A user-facing request/business validation rejection (HTTP 400 by default). */
public class InvalidRequestException extends RuntimeException {

    private final String errorCode;
    private final String field;

    public InvalidRequestException(String message) {
        this(message, "INVALID_REQUEST", null);
    }

    public InvalidRequestException(String message, String errorCode, String field) {
        super(message);
        this.errorCode = errorCode == null ? "INVALID_REQUEST" : errorCode;
        this.field = field;
    }

    public static InvalidRequestException field(String field, String message, String errorCode) {
        return new InvalidRequestException(message, errorCode, field);
    }

    public String getErrorCode() { return errorCode; }
    public String getField() { return field; }
}
