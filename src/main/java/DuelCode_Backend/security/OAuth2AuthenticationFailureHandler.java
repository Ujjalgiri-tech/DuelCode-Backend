package DuelCode_Backend.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Invoked when Google OAuth2 login fails (including invalid/missing OAuth2
 * {@code state}, token exchange errors, etc.). Redirects the frontend to an
 * error page. No secrets or OAuth tokens are exposed; only a generic message.
 */
@Component
public class OAuth2AuthenticationFailureHandler implements AuthenticationFailureHandler {

    private final String failureRedirect;

    public OAuth2AuthenticationFailureHandler(
        @Value("${oauth2.login-failure-redirect:${frontend.url:http://localhost:5173}/auth/error}")
        String failureRedirect) {
        this.failureRedirect = failureRedirect;
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request,
                                        HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {
        // Do not leak detailed provider errors/secrets; keep a short generic code.
        String error = URLEncoder.encode("oauth2_authentication_failed", StandardCharsets.UTF_8);
        String separator = failureRedirect.contains("?") ? "&" : "?";
        response.sendRedirect(failureRedirect + separator + "error=" + error);
    }
}
