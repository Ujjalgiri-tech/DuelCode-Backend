package DuelCode_backend.security;

import DuelCode_backend.exception.OAuth2AuthenticationException;
import DuelCode_backend.model.User;
import DuelCode_backend.service.AuthService;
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
 * Handles a successful Google OAuth2 login.
 *
 * <p>Security rules:
 * <ul>
 *   <li>Only a verified Google email is accepted (no account merge on an
 *       unverified email).</li>
 *   <li>Existing accounts are reused; new accounts get ROLE_USER only.</li>
 *   <li>Deactivated accounts are never silently re-activated.</li>
 *   <li>The DuelCode JWT is NOT placed in the URL. A single-use, 60-second
 *       handoff code is sent to the frontend, which exchanges it over HTTPS
 *       (POST /api/auth/oauth2/exchange) for the JWT + user profile.</li>
 * </ul>
 */
@Component
public class OAuth2AuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private final AuthService authService;
    private final OAuth2HandoffService handoffService;
    private final String successRedirect;
    private final String failureRedirect;

    public OAuth2AuthenticationSuccessHandler(
        AuthService authService,
        OAuth2HandoffService handoffService,
        @Value("${oauth2.login-success-redirect:${frontend.url:http://localhost:5173}/auth/callback}")
        String successRedirect,
        @Value("${oauth2.login-failure-redirect:${frontend.url:http://localhost:5173}/auth/error}")
        String failureRedirect) {
        this.authService = authService;
        this.handoffService = handoffService;
        this.successRedirect = successRedirect;
        this.failureRedirect = failureRedirect;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        if (!(authentication instanceof OAuth2AuthenticationToken oauthToken)) {
            response.sendRedirect(appendParam(failureRedirect, "error", "unexpected_authentication_type"));
            return;
        }

        OAuth2User oAuth2User = oauthToken.getPrincipal();
        if (oAuth2User == null) {
            response.sendRedirect(appendParam(failureRedirect, "error", "oauth2_user_null"));
            return;
        }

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

        // Never merge or create accounts from an unverified Google email.
        Object verifiedAttr = oAuth2User.getAttribute("email_verified");
        boolean emailVerified = Boolean.TRUE.equals(verifiedAttr)
            || "true".equalsIgnoreCase(String.valueOf(verifiedAttr));
        if (!emailVerified) {
            response.sendRedirect(appendParam(failureRedirect, "error", "email_not_verified"));
            return;
        }

        String normalizedEmail = email.trim().toLowerCase();
        User user = authService.registerOrGetUser(googleId, normalizedEmail, name, picture);

        if (!user.isActive()) {
            response.sendRedirect(appendParam(failureRedirect, "error", "account_disabled"));
            return;
        }

        String token = authService.generateToken(user);
        String handoffCode = handoffService.create(token);

        response.sendRedirect(appendParam(successRedirect, "code", handoffCode));
    }

    private String appendParam(String url, String key, String value) {
        String separator = url.contains("?") ? "&" : "?";
        return url + separator + key + "=" + URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
