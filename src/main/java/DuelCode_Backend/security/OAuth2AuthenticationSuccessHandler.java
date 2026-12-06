package DuelCode_Backend.security;

import DuelCode_Backend.exception.OAuth2AuthenticationException;
import DuelCode_Backend.model.User;
import DuelCode_Backend.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Invoked after a successful Google OAuth2 login.
 * <ul>
 *   <li>Registers a new user on first login (Google id, name, email, picture).</li>
 *   <li>Authenticates an existing account otherwise.</li>
 *   <li>Generates a secure application JWT and redirects the frontend.</li>
 * </ul>
 * OAuth2 {@code state} was validated by Spring Security. No OAuth tokens or
 * secrets are logged/exposed; only the issued application JWT is passed along.
 */
@Component
public class OAuth2AuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private final AuthService authService;
    private final String successRedirect;
    private final String failureRedirect;

    public OAuth2AuthenticationSuccessHandler(
        AuthService authService,
        @Value("${oauth2.login-success-redirect:${frontend.url:http://localhost:5173}/auth/callback}")
        String successRedirect,
        @Value("${oauth2.login-failure-redirect:${frontend.url:http://localhost:5173}/auth/error}")
        String failureRedirect) {
        this.authService = authService;
        this.successRedirect = successRedirect;
        this.failureRedirect = failureRedirect;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        if (!(authentication instanceof OAuth2AuthenticationToken oauthToken)) {
            response.sendRedirect(appendError(failureRedirect, "unexpected_authentication_type"));
            return;
        }

        OAuth2User oAuth2User = oauthToken.getPrincipal();

        String email = oAuth2User.getAttribute("email");
        String name = oAuth2User.getAttribute("name");
        String picture = oAuth2User.getAttribute("picture");
        String googleId = oAuth2User.getAttribute("sub");
        if (googleId == null) {
            googleId = oAuth2User.getAttribute("id");
        }

        if (email == null || email.isBlank()) {
            throw new OAuth2AuthenticationException("Google account did not return an email address");
        }

        User user = authService.registerOrGetUser(googleId, email, name, picture);

        if (!user.isActive()) {
            response.sendRedirect(appendError(failureRedirect, "account_disabled"));
            return;
        }

        String token = authService.generateToken(user);

        String separator = successRedirect.contains("?") ? "&" : "?";
        response.sendRedirect(successRedirect + separator + "token=" + URLEncoder.encode(token, StandardCharsets.UTF_8));
    }

    private String appendError(String url, String error) {
        String separator = url.contains("?") ? "&" : "?";
        return url + separator + "error=" + URLEncoder.encode(error, StandardCharsets.UTF_8);
    }
}
