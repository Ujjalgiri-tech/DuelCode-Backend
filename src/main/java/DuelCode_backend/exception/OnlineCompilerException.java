package DuelCode_backend.exception;

import org.springframework.http.HttpStatus;

/**
 * Error raised by the OnlineCompiler.io integration. Carries a safe, public
 * message (never the API key, upstream body dump or stack trace).
 */
public class OnlineCompilerException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public OnlineCompilerException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public OnlineCompilerException(HttpStatus status, String code, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() { return status; }
    public String getCode() { return code; }

    public static OnlineCompilerException missingKey() {
        return new OnlineCompilerException(HttpStatus.SERVICE_UNAVAILABLE, "MISSING_API_KEY",
            "OnlineCompiler API key is not configured.");
    }

    public static OnlineCompilerException unavailable() {
        return new OnlineCompilerException(HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE",
            "Code execution service is temporarily unavailable.");
    }

    public static OnlineCompilerException rateLimited() {
        return new OnlineCompilerException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED",
            "Execution limit reached. Please try again later.");
    }

    public static OnlineCompilerException badRequest(String message) {
        return new OnlineCompilerException(HttpStatus.BAD_REQUEST, "PROVIDER_REJECTED", message);
    }

    public static OnlineCompilerException compilerUnavailable(String compiler) {
        return new OnlineCompilerException(HttpStatus.SERVICE_UNAVAILABLE, "COMPILER_UNAVAILABLE",
            "Compiler " + compiler + " is not available. Check the OnlineCompiler compiler configuration.");
    }

    public static OnlineCompilerException internal() {
        return new OnlineCompilerException(HttpStatus.BAD_GATEWAY, "PROVIDER_ERROR",
            "Code execution service returned an invalid response.");
    }
}
