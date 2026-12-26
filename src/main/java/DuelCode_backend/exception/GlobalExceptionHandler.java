package DuelCode_backend.exception;

import DuelCode_backend.common.ApiResponse;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Centralized exception handling. Every error uses the same ApiResponse
 * envelope with safe user messages, errorCode and correlation data. Raw
 * exception messages, stack traces, SQL and secrets are logged server-side
 * only and never returned to clients.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // Message catalogue (user-friendly, no implementation details)
    private static final String MSG_LOGIN_REQUIRED = "Please log in to continue.";
    private static final String MSG_FORBIDDEN = "You don't have permission to access this resource.";
    private static final String MSG_NOT_FOUND = "We couldn't find what you're looking for.";
    private static final String MSG_CONFLICT = "This account or information already exists.";
    private static final String MSG_INVALID = "Please check your input and try again.";
    private static final String MSG_UNREADABLE = "The request format is invalid. Please check the data and try again.";
    private static final String MSG_INTERNAL = "Something went wrong on our side. Please try again.";
    private static final String MSG_UNAVAILABLE = "The service is temporarily unavailable. Please try again.";
    private static final String MSG_EMAIL_FAILED = "We couldn't send your email right now. Please try again later.";
    private static final String MSG_EXECUTION_UNAVAILABLE = "Code execution is temporarily unavailable. Please try again.";
    private static final String MSG_RATE_LIMIT = "Too many requests. Please wait a moment and try again.";

    // --- Not found ---
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
        String message = safeOr(ex.getMessage(), MSG_NOT_FOUND, true);
        return fail(HttpStatus.NOT_FOUND, "NOT_FOUND", message, null, request);
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleEntityNotFound(EntityNotFoundException ex, HttpServletRequest request) {
        log.debug("Entity not found: {}", ex.getMessage());
        return fail(HttpStatus.NOT_FOUND, "NOT_FOUND", MSG_NOT_FOUND, null, request);
    }

    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<ApiResponse<Void>> handleNoHandler(Exception ex, HttpServletRequest request) {
        return fail(HttpStatus.NOT_FOUND, "NOT_FOUND", MSG_NOT_FOUND, null, request);
    }

    // --- Bad request / validation ---
    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidRequest(InvalidRequestException ex, HttpServletRequest request) {
        String safeDetail = safeOr(ex.getMessage(), MSG_INVALID, true);
        Map<String, String> fieldErrors = ex.getField() == null ? null
            : Map.of(ex.getField(), safeDetail);
        String message = fieldErrors == null ? safeDetail
            : "Please correct the highlighted field.";
        return fail(HttpStatus.BAD_REQUEST, ex.getErrorCode(), message, fieldErrors, request);
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiResponse<Void>> handleConflict(ConflictException ex, HttpServletRequest request) {
        String safeDetail = safeOr(ex.getMessage(), MSG_CONFLICT, true);
        Map<String, String> fieldErrors = ex.getField() == null ? null
            : Map.of(ex.getField(), safeDetail);
        String message = fieldErrors == null ? safeDetail
            : "Please correct the highlighted field.";
        return fail(HttpStatus.CONFLICT, ex.getErrorCode(), message, fieldErrors, request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String field = (error instanceof FieldError fe) ? fe.getField() : error.getObjectName();
            String msg = safeOr(error.getDefaultMessage(), MSG_INVALID, true);
            errors.putIfAbsent(field, msg);
        });
        return fail(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED",
            "Please check the highlighted fields.", errors, request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraintViolation(ConstraintViolationException ex, HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (ex.getConstraintViolations() != null) {
            for (ConstraintViolation<?> v : ex.getConstraintViolations()) {
                String path = v.getPropertyPath() == null ? "request" : v.getPropertyPath().toString();
                int dot = path.lastIndexOf('.');
                String field = dot >= 0 ? path.substring(dot + 1) : path;
                errors.putIfAbsent(field, safeOr(v.getMessage(), MSG_INVALID, true));
            }
        }
        return fail(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED",
            "Please check the highlighted fields.", errors.isEmpty() ? null : errors, request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        Map<String, String> errors = ex.getName() == null ? null
            : Map.of(ex.getName(), "Invalid value for " + ex.getName() + ".");
        return fail(HttpStatus.BAD_REQUEST, "INVALID_PARAMETER",
            "One or more request parameters are invalid.", errors, request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnreadable(HttpMessageNotReadableException ex, HttpServletRequest request) {
        log.debug("Unreadable request body: {}", ex.getMostSpecificCause().getMessage());
        return fail(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST_BODY", MSG_UNREADABLE, null, request);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingParam(MissingServletRequestParameterException ex, HttpServletRequest request) {
        Map<String, String> errors = ex.getParameterName() == null ? null
            : Map.of(ex.getParameterName(), "This parameter is required.");
        return fail(HttpStatus.BAD_REQUEST, "MISSING_PARAMETER",
            "A required request parameter is missing.", errors, request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalArgument(IllegalArgumentException ex, HttpServletRequest request) {
        log.debug("Illegal argument: {}", ex.getMessage());
        return fail(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", MSG_INVALID, null, request);
    }

    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleMaxUpload(org.springframework.web.multipart.MaxUploadSizeExceededException ex, HttpServletRequest request) {
        return fail(HttpStatus.PAYLOAD_TOO_LARGE, "FILE_TOO_LARGE", "The image must not exceed 10 MB.", null, request);
    }

    @ExceptionHandler(org.springframework.web.multipart.MultipartException.class)
    public ResponseEntity<ApiResponse<Void>> handleMultipart(org.springframework.web.multipart.MultipartException ex, HttpServletRequest request) {
        return fail(HttpStatus.BAD_REQUEST, "INVALID_UPLOAD", "Invalid image upload request.", null, request);
    }

    @ExceptionHandler(ContestException.class)
    public ResponseEntity<ApiResponse<Void>> handleContest(ContestException ex, HttpServletRequest request) {
        return fail(HttpStatus.BAD_REQUEST, "CONTEST_ERROR", safeOr(ex.getMessage(), MSG_INVALID, false), null, request);
    }

    // --- Auth / OAuth2 / JWT ---
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiResponse<Void>> handleBadCredentials(BadCredentialsException ex, HttpServletRequest request) {
        String raw = ex.getMessage();
        if (raw != null && raw.toLowerCase().contains("current password")) {
            return fail(HttpStatus.UNAUTHORIZED, "INVALID_CURRENT_PASSWORD",
                "Current password is incorrect.", Map.of("currentPassword", "Current password is incorrect."), request);
        }
        return fail(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
            "Invalid email or password. Please check your details and try again.", null, request);
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ApiResponse<Void>> handleDisabled(DisabledException ex, HttpServletRequest request) {
        String raw = ex.getMessage();
        if (raw != null && raw.toLowerCase().contains("must change your password")) {
            return fail(HttpStatus.UNAUTHORIZED, "PASSWORD_CHANGE_REQUIRED",
                "You must change your password before continuing.", null, request);
        }
        String message = raw != null && raw.toLowerCase().contains("not verified")
            ? "Please verify your email address before logging in."
            : "This account is not active. Please contact support.";
        return fail(HttpStatus.UNAUTHORIZED, "ACCOUNT_DISABLED", message, null, request);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthentication(AuthenticationException ex, HttpServletRequest request) {
        log.debug("Authentication failure: {}", ex.getMessage());
        return fail(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", MSG_LOGIN_REQUIRED, null, request);
    }

    @ExceptionHandler(JwtAuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleJwt(JwtAuthenticationException ex, HttpServletRequest request) {
        String raw = ex.getMessage() == null ? "" : ex.getMessage().toLowerCase();
        if (raw.contains("expired")) {
            return fail(HttpStatus.UNAUTHORIZED, "TOKEN_EXPIRED",
                "Your session has expired. Please log in again.", null, request);
        }
        return fail(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN",
            "Your session is invalid. Please log in again.", null, request);
    }

    @ExceptionHandler(io.jsonwebtoken.ExpiredJwtException.class)
    public ResponseEntity<ApiResponse<Void>> handleExpiredJwt(io.jsonwebtoken.ExpiredJwtException ex, HttpServletRequest request) {
        return fail(HttpStatus.UNAUTHORIZED, "TOKEN_EXPIRED",
            "Your session has expired. Please log in again.", null, request);
    }

    @ExceptionHandler(io.jsonwebtoken.JwtException.class)
    public ResponseEntity<ApiResponse<Void>> handleJjwt(io.jsonwebtoken.JwtException ex, HttpServletRequest request) {
        return fail(HttpStatus.UNAUTHORIZED, "INVALID_TOKEN",
            "Your session is invalid. Please log in again.", null, request);
    }

    @ExceptionHandler(DuelCode_backend.exception.OAuth2AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleOAuth2(DuelCode_backend.exception.OAuth2AuthenticationException ex, HttpServletRequest request) {
        log.warn("OAuth2 authentication failure: {}", ex.getMessage());
        return fail(HttpStatus.UNAUTHORIZED, "OAUTH2_FAILED",
            "Google sign-in could not be completed. Please try again.", null, request);
    }

    @ExceptionHandler(org.springframework.security.oauth2.core.OAuth2AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleOAuth2Spring(org.springframework.security.oauth2.core.OAuth2AuthenticationException ex, HttpServletRequest request) {
        log.warn("OAuth2 authentication failure: {}", ex.getError() == null ? "unknown" : ex.getError().getErrorCode());
        return fail(HttpStatus.UNAUTHORIZED, "OAUTH2_FAILED",
            "Google sign-in could not be completed. Please try again.", null, request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        log.debug("Access denied: {}", ex.getMessage());
        return fail(HttpStatus.FORBIDDEN, "FORBIDDEN", MSG_FORBIDDEN, null, request);
    }

    // --- Rate limiting ---
    @ExceptionHandler(DuelCode_backend.exception.RateLimitException.class)
    public ResponseEntity<ApiResponse<Void>> handleRateLimit(DuelCode_backend.exception.RateLimitException ex, HttpServletRequest request) {
        return fail(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED", MSG_RATE_LIMIT, null, request);
    }

    // --- Email delivery ---
    @ExceptionHandler(EmailDeliveryException.class)
    public ResponseEntity<ApiResponse<Void>> handleEmailDelivery(EmailDeliveryException ex, HttpServletRequest request) {
        log.warn("Email delivery failure: {}", ex.getMessage());
        return fail(HttpStatus.SERVICE_UNAVAILABLE, "EMAIL_DELIVERY_FAILED", MSG_EMAIL_FAILED, null, request);
    }

    // --- Adaptive learning engine ---
    @ExceptionHandler(AdaptiveEngineException.class)
    public ResponseEntity<ApiResponse<Void>> handleAdaptiveEngine(AdaptiveEngineException ex, HttpServletRequest request) {
        log.warn("Adaptive engine unavailable: {}", ex.getMessage());
        return fail(HttpStatus.SERVICE_UNAVAILABLE, "ADAPTIVE_ENGINE_UNAVAILABLE",
            "Recommendations are temporarily unavailable. Please try again.", null, request);
    }

    // --- Judge0 / code execution ---
    @ExceptionHandler(Judge0Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleJudge0(Judge0Exception ex, HttpServletRequest request) {
        log.warn("Judge0 execution failure: {}", ex.getMessage());
        return fail(HttpStatus.BAD_GATEWAY, "EXECUTION_SERVICE_ERROR", MSG_EXECUTION_UNAVAILABLE, null, request);
    }

    @ExceptionHandler(CodeExecutionException.class)
    public ResponseEntity<ApiResponse<Void>> handleCodeExecution(CodeExecutionException ex, HttpServletRequest request) {
        log.warn("Code execution failure: {}", ex.getMessage());
        return fail(HttpStatus.BAD_GATEWAY, "EXECUTION_SERVICE_ERROR", MSG_EXECUTION_UNAVAILABLE, null, request);
    }

    @ExceptionHandler(OnlineCompilerException.class)
    public ResponseEntity<ApiResponse<Void>> handleOnlineCompiler(OnlineCompilerException ex, HttpServletRequest request) {
        HttpStatus status = ex.getStatus() == null ? HttpStatus.SERVICE_UNAVAILABLE : ex.getStatus();
        log.warn("OnlineCompiler error [{}]: {}", ex.getCode(), ex.getMessage());
        String message;
        String code = ex.getCode() == null ? "EXECUTION_SERVICE_ERROR" : ex.getCode();
        if (status == HttpStatus.TOO_MANY_REQUESTS) {
            status = HttpStatus.TOO_MANY_REQUESTS;
            message = MSG_RATE_LIMIT;
        } else if (status == HttpStatus.BAD_REQUEST) {
            message = safeOr(ex.getMessage(), "The code execution request was rejected. Please check your code and language.", false);
        } else {
            status = HttpStatus.SERVICE_UNAVAILABLE;
            message = MSG_EXECUTION_UNAVAILABLE;
        }
        return fail(status, code, message, null, request);
    }

    // --- Database ---
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("Data integrity violation: {}", ex.getMostSpecificCause() == null ? ex.getMessage() : ex.getMostSpecificCause().getMessage());
        return fail(HttpStatus.CONFLICT, "CONFLICT", MSG_CONFLICT, null, request);
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataAccess(DataAccessException ex, HttpServletRequest request) {
        log.error("Database error", ex);
        return fail(HttpStatus.SERVICE_UNAVAILABLE, "DATABASE_UNAVAILABLE", MSG_UNAVAILABLE, null, request);
    }

    // --- Fallback ---
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneric(Exception ex, HttpServletRequest request) {
        log.error("Unhandled error", ex);
        return fail(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", MSG_INTERNAL, null, request);
    }

    // --- helpers ---

    private ResponseEntity<ApiResponse<Void>> fail(HttpStatus status, String errorCode, String message,
                                                   Map<String, String> fieldErrors, HttpServletRequest request) {
        String traceId = resolveTraceId(request);
        String path = request == null ? null : request.getRequestURI();
        ApiResponse<Void> body = ApiResponse.error(status.value(), message, errorCode, fieldErrors, path, traceId);
        return ResponseEntity.status(status).body(body);
    }

    private String resolveTraceId(HttpServletRequest request) {
        String traceId = request == null ? null : request.getHeader("X-Request-Id");
        if (traceId == null || traceId.isBlank()) traceId = MDC.get("traceId");
        if (traceId == null || traceId.isBlank()) traceId = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        MDC.put("traceId", traceId);
        return traceId;
    }

    /** Returns a user-safe message. Messages that look like internal details are replaced. */
    private String safeOr(String raw, String fallback, boolean allowRaw) {
        if (!allowRaw || raw == null || raw.isBlank()) return fallback;
        String lower = raw.toLowerCase();
        if (lower.contains("exception") || lower.contains("sql") || lower.contains("jdbc")
                || lower.contains("stack") || lower.contains("java.") || lower.contains("org.springframework")
                || lower.contains("token ") || lower.contains("secret")) {
            return fallback;
        }
        return raw;
    }
}
