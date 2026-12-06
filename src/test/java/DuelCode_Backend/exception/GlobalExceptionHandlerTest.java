package DuelCode_Backend.exception;

import DuelCode_Backend.common.ApiResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void notFound() {
        ResponseEntity<ApiResponse<Void>> r = handler.handleNotFound(new ResourceNotFoundException("x"));
        assertEquals(HttpStatus.NOT_FOUND, r.getStatusCode());
        assertFalse(r.getBody().isSuccess());
        assertEquals(404, r.getBody().getStatus());
    }

    @Test
    void invalidRequest() {
        assertEquals(HttpStatus.BAD_REQUEST, handler.handleInvalidRequest(new InvalidRequestException("bad")).getStatusCode());
    }

    @Test
    void validationErrors() {
        var target = new Object();
        var binding = new BeanPropertyBindingResult(target, "x");
        binding.addError(new FieldError("x", "title", "must not be blank"));
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(null, binding);
        ResponseEntity<ApiResponse<Map<String, String>>> r = handler.handleValidation(ex);
        assertEquals(HttpStatus.BAD_REQUEST, r.getStatusCode());
        assertTrue(r.getBody().getData().containsKey("title"));
    }

    @Test
    void unauthorized() {
        assertEquals(HttpStatus.UNAUTHORIZED, handler.handleAuthentication(new AuthenticationException("no") {}).getStatusCode());
        assertEquals(HttpStatus.UNAUTHORIZED, handler.handleJwt(new JwtAuthenticationException("bad jwt")).getStatusCode());
    }

    @Test
    void forbidden() {
        assertEquals(HttpStatus.FORBIDDEN, handler.handleAccessDenied(new AccessDeniedException("nope")).getStatusCode());
    }

    @Test
    void judge0Failure() {
        assertEquals(HttpStatus.BAD_GATEWAY, handler.handleJudge0(new Judge0Exception("down")).getStatusCode());
    }

    @Test
    void codeExecutionError() {
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, handler.handleCodeExecution(new CodeExecutionException("x")).getStatusCode());
    }

    @Test
    void genericFallback() {
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, handler.handleGeneric(new RuntimeException("x")).getStatusCode());
    }

    @Test
    void consistentEnvelope() {
        ApiResponse<Void> body = handler.handleNotFound(new ResourceNotFoundException("m")).getBody();
        assertFalse(body.isSuccess());
        assertNotNull(body.getMessage());
        assertTrue(body.getTimestamp() > 0);
    }
}
