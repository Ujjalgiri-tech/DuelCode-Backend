package DuelCode_backend.security;

import DuelCode_backend.common.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.UUID;

@Component
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

        String jwtError = request == null ? null : (String) request.getAttribute("jwt.error");
        String errorCode = "UNAUTHORIZED";
        String message = "Please log in to continue.";
        if ("expired".equals(jwtError)) {
            errorCode = "TOKEN_EXPIRED";
            message = "Your session has expired. Please log in again.";
        } else if ("invalid".equals(jwtError)) {
            errorCode = "INVALID_TOKEN";
            message = "Your session is invalid. Please log in again.";
        }

        String traceId = request == null ? null : request.getHeader("X-Request-Id");
        if (traceId == null || traceId.isBlank()) {
            traceId = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        }
        ApiResponse<Void> error = ApiResponse.error(HttpServletResponse.SC_UNAUTHORIZED, message,
            errorCode, null, request == null ? null : request.getRequestURI(), traceId);
        response.getWriter().write(objectMapper.writeValueAsString(error));
    }
}
