package DuelCode_backend.exception;

import DuelCode_backend.common.ApiResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/demo");

    @Test
    void notFound() {
        ResponseEntity<ApiResponse<Void>> r = handler.handleNotFound(new ResourceNotFoundException("Problem not found"), req);
        assertEquals(HttpStatus.NOT_FOUND, r.getStatusCode());
        assertFalse(r.getBody().isSuccess());
        assertEquals(404, r.getBody().getStatus());
        assertEquals("NOT_FOUND", r.getBody().getErrorCode());
        assertEquals("/api/demo", r.getBody().getRequestPath());
        assertNotNull(r.getBody().getTraceId());
    }

    @Test
    void invalidRequest() {
        ResponseEntity<ApiResponse<Void>> r = handler.handleInvalidRequest(new InvalidRequestException("bad"), req);
        assertEquals(HttpStatus.BAD_REQUEST, r.getStatusCode());
        assertEquals("INVALID_REQUEST", r.getBody().getErrorCode());
    }

    @Test
    void structuredFieldError() {
        ResponseEntity<ApiResponse<Void>> r = handler.handleInvalidRequest(
            InvalidRequestException.field("password", "Your password must contain at least 8 characters.", "PASSWORD_POLICY"), req);
        assertEquals(HttpStatus.BAD_REQUEST, r.getStatusCode());
        assertEquals("PASSWORD_POLICY", r.getBody().getErrorCode());
        assertEquals("Your password must contain at least 8 characters.", r.getBody().getFieldErrors().get("password"));
    }

    @Test
    void duplicateConflictIs409() {
        ResponseEntity<ApiResponse<Void>> r = handler.handleConflict(
            ConflictException.field("email", "An account with this email already exists.", "EMAIL_ALREADY_EXISTS"), req);
        assertEquals(HttpStatus.CONFLICT, r.getStatusCode());
        assertEquals("EMAIL_ALREADY_EXISTS", r.getBody().getErrorCode());
        assertTrue(r.getBody().getFieldErrors().containsKey("email"));
    }

    @Test
    void validationErrors() {
        var target = new Object();
        var binding = new BeanPropertyBindingResult(target, "x");
        binding.addError(new FieldError("x", "title", "must not be blank"));
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(null, binding);
        ResponseEntity<ApiResponse<Void>> r = handler.handleValidation(ex, req);
        assertEquals(HttpStatus.BAD_REQUEST, r.getStatusCode());
        assertEquals("VALIDATION_FAILED", r.getBody().getErrorCode());
        assertEquals("must not be blank", r.getBody().getFieldErrors().get("title"));
    }

    @Test
    void constraintViolationReturnsFieldErrors() {
        ConstraintViolation<?> violation = mock(ConstraintViolation.class);
        Path path = mock(Path.class);
        when(path.toString()).thenReturn("register.password");
        when(violation.getPropertyPath()).thenReturn(path);
        when(violation.getMessage()).thenReturn("Password is required");
        ResponseEntity<ApiResponse<Void>> r = handler.handleConstraintViolation(
            new ConstraintViolationException(Set.of(violation)), req);
        assertEquals(HttpStatus.BAD_REQUEST, r.getStatusCode());
        assertEquals("Password is required", r.getBody().getFieldErrors().get("password"));
    }

    @Test
    void badCredentialsDoesNotRevealAccountExistence() {
        ResponseEntity<ApiResponse<Void>> r = handler.handleBadCredentials(new BadCredentialsException("Invalid credentials"), req);
        assertEquals(HttpStatus.UNAUTHORIZED, r.getStatusCode());
        assertEquals("INVALID_CREDENTIALS", r.getBody().getErrorCode());
        assertEquals("Invalid email or password. Please check your details and try again.", r.getBody().getMessage());
        assertFalse(r.getBody().getMessage().contains("Invalid credentials"));
    }

    @Test
    void disabledMustChangePasswordKeepsFrontendContract() {
        ResponseEntity<ApiResponse<Void>> r = handler.handleDisabled(
            new org.springframework.security.authentication.DisabledException("You must change your password before continuing."), req);
        assertEquals(HttpStatus.UNAUTHORIZED, r.getStatusCode());
        assertEquals("PASSWORD_CHANGE_REQUIRED", r.getBody().getErrorCode());
    }

    @Test
    void unauthorized() {
        assertEquals(HttpStatus.UNAUTHORIZED,
            handler.handleAuthentication(new AuthenticationException("no") {}, req).getStatusCode());
        ResponseEntity<ApiResponse<Void>> jwt = handler.handleJwt(new JwtAuthenticationException("bad jwt"), req);
        assertEquals(HttpStatus.UNAUTHORIZED, jwt.getStatusCode());
        assertEquals("INVALID_TOKEN", jwt.getBody().getErrorCode());
        ResponseEntity<ApiResponse<Void>> expired = handler.handleJwt(new JwtAuthenticationException("expired"), req);
        assertEquals("TOKEN_EXPIRED", expired.getBody().getErrorCode());
    }

    @Test
    void forbidden() {
        ResponseEntity<ApiResponse<Void>> r = handler.handleAccessDenied(new AccessDeniedException("nope"), req);
        assertEquals(HttpStatus.FORBIDDEN, r.getStatusCode());
        assertEquals("FORBIDDEN", r.getBody().getErrorCode());
    }

    @Test
    void judge0FailureIsSafe502() {
        ResponseEntity<ApiResponse<Void>> r = handler.handleJudge0(new Judge0Exception("down at http://secret"), req);
        assertEquals(HttpStatus.BAD_GATEWAY, r.getStatusCode());
        assertEquals("EXECUTION_SERVICE_ERROR", r.getBody().getErrorCode());
        assertFalse(r.getBody().getMessage().contains("secret"));
    }

    @Test
    void onlineCompilerFailureDoesNotExposeProviderDetails() {
        ResponseEntity<ApiResponse<Void>> r = handler.handleOnlineCompiler(OnlineCompilerException.unavailable(), req);
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, r.getStatusCode());
        assertEquals("SERVICE_UNAVAILABLE", r.getBody().getErrorCode());
        assertEquals("Code execution is temporarily unavailable. Please try again.", r.getBody().getMessage());
    }

    @Test
    void emailDeliveryFailureIsFriendly() {
        ResponseEntity<ApiResponse<Void>> r = handler.handleEmailDelivery(
            new EmailDeliveryException("SMTPAuthenticationFailedException admin@example.com"), req);
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, r.getStatusCode());
        assertEquals("EMAIL_DELIVERY_FAILED", r.getBody().getErrorCode());
        assertFalse(r.getBody().getMessage().contains("SMTP"));
        assertFalse(r.getBody().getMessage().contains("admin@example.com"));
    }

    @Test
    void genericFallbackDoesNotLeakInternals() {
        ResponseEntity<ApiResponse<Void>> r = handler.handleGeneric(
            new RuntimeException("java.sql.SQLException: SELECT * FROM users"), req);
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, r.getStatusCode());
        assertEquals("INTERNAL_ERROR", r.getBody().getErrorCode());
        assertEquals("Something went wrong on our side. Please try again.", r.getBody().getMessage());
        assertFalse(r.getBody().getMessage().contains("SQL"));
    }

    @Test
    void consistentEnvelope() {
        ApiResponse<Void> body = handler.handleNotFound(new ResourceNotFoundException("m"), req).getBody();
        assertFalse(body.isSuccess());
        assertNotNull(body.getMessage());
        assertNotNull(body.getErrorCode());
        assertTrue(body.getTimestamp() > 0);
        assertNotNull(body.getTraceId());
        assertNotNull(body.getRequestPath());
    }
}
