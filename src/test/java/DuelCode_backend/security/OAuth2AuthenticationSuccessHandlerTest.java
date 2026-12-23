package DuelCode_backend.security;

import DuelCode_backend.Enum.AccountStatus;
import DuelCode_backend.model.User;
import DuelCode_backend.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OAuth2AuthenticationSuccessHandlerTest {

    @Mock AuthService authService;
    @Mock OAuth2HandoffService handoffService;
    @Mock HttpServletRequest request;
    @Mock HttpServletResponse response;

    private OAuth2AuthenticationToken authentication(Map<String, Object> attrs) {
        DefaultOAuth2User principal = new DefaultOAuth2User(AuthorityUtils.createAuthorityList("ROLE_USER"), attrs, "sub");
        return new OAuth2AuthenticationToken(principal, principal.getAuthorities(), "google");
    }

    private OAuth2AuthenticationSuccessHandler handler() {
        return new OAuth2AuthenticationSuccessHandler(
            authService, handoffService,
            "http://localhost:5173/auth/callback", "http://localhost:5173/auth/error");
    }

    @Test
    void registersUserIssuesSingleUseHandoffCodeAndNeverPutsJwtInUrl() throws Exception {
        Map<String, Object> attrs = new HashMap<>();
        attrs.put("sub", "google-sub-1");
        attrs.put("email", "user@example.com");
        attrs.put("email_verified", true);
        attrs.put("name", "User One");
        attrs.put("picture", "http://pic");

        User user = User.builder().id(1L).email("user@example.com").username("user")
            .googleId("google-sub-1").accountStatus(AccountStatus.ACTIVE).build();
        when(authService.registerOrGetUser("google-sub-1", "user@example.com", "User One", "http://pic")).thenReturn(user);
        when(authService.generateToken(user)).thenReturn("signed-jwt");
        when(handoffService.create("signed-jwt")).thenReturn("one-time-code");

        handler().onAuthenticationSuccess(request, response, authentication(attrs));

        verify(authService).registerOrGetUser("google-sub-1", "user@example.com", "User One", "http://pic");
        verify(authService).generateToken(user);
        verify(handoffService).create("signed-jwt");
        verify(response).sendRedirect(argThat(url ->
            url.equals("http://localhost:5173/auth/callback?code=one-time-code")
                && !url.contains("token=")));
    }

    @Test
    void unverifiedGoogleEmailIsRejectedAndNoAccountIsMerged() throws Exception {
        Map<String, Object> attrs = new HashMap<>();
        attrs.put("sub", "g");
        attrs.put("email", "u@e.com");
        attrs.put("email_verified", false);

        handler().onAuthenticationSuccess(request, response, authentication(attrs));

        verifyNoInteractions(authService, handoffService);
        verify(response).sendRedirect(argThat(url -> url.contains("error=email_not_verified")));
    }

    @Test
    void disabledAccountRedirectsToFailureAndIssuesNoToken() throws Exception {
        Map<String, Object> attrs = new HashMap<>();
        attrs.put("sub", "g");
        attrs.put("email", "u@e.com");
        attrs.put("email_verified", true);
        User disabled = User.builder().id(1L).email("u@e.com").username("u").accountStatus(AccountStatus.DEACTIVATED).build();
        when(authService.registerOrGetUser(any(), anyString(), any(), any())).thenReturn(disabled);

        handler().onAuthenticationSuccess(request, response, authentication(attrs));

        verify(authService, never()).generateToken(any());
        verifyNoInteractions(handoffService);
        verify(response).sendRedirect(argThat(url -> url.contains("error=account_disabled")));
    }

    @Test
    void missingEmailFails() {
        Map<String, Object> attrs = new HashMap<>();
        attrs.put("sub", "g");
        attrs.put("email_verified", true);
        assertThrows(
            DuelCode_backend.exception.OAuth2AuthenticationException.class,
            () -> handler().onAuthenticationSuccess(request, response, authentication(attrs)));
        verifyNoInteractions(authService, handoffService);
    }
}
