package DuelCode_Backend.security;

import DuelCode_Backend.Enum.AccountStatus;
import DuelCode_Backend.model.User;
import DuelCode_Backend.service.AuthService;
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

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OAuth2AuthenticationSuccessHandlerTest {

    @Mock AuthService authService;
    @Mock HttpServletRequest request;
    @Mock HttpServletResponse response;

    private OAuth2AuthenticationToken authentication(Map<String, Object> attrs) {
        DefaultOAuth2User principal = new DefaultOAuth2User(AuthorityUtils.createAuthorityList("ROLE_USER"), attrs, "sub");
        return new OAuth2AuthenticationToken(principal, principal.getAuthorities(), "google");
    }

    @Test
    void registersUserIssuesJwtAndRedirects() throws Exception {
        Map<String, Object> attrs = new HashMap<>();
        attrs.put("sub", "google-sub-1");
        attrs.put("email", "user@example.com");
        attrs.put("name", "User One");
        attrs.put("picture", "http://pic");

        User user = User.builder().id(1L).email("user@example.com").username("user")
            .googleId("google-sub-1").accountStatus(AccountStatus.ACTIVE).build();
        when(authService.registerOrGetUser("google-sub-1", "user@example.com", "User One", "http://pic")).thenReturn(user);
        when(authService.generateToken(user)).thenReturn("signed-jwt");

        OAuth2AuthenticationSuccessHandler handler = new OAuth2AuthenticationSuccessHandler(
            authService, "http://localhost:5173/auth/callback", "http://localhost:5173/auth/error");

        handler.onAuthenticationSuccess(request, response, authentication(attrs));

        verify(authService).registerOrGetUser("google-sub-1", "user@example.com", "User One", "http://pic");
        verify(authService).generateToken(user);
        verify(response).sendRedirect(argThat(url -> url.contains("token=signed-jwt") && url.contains("http://localhost:5173/auth/callback")));
    }

    @Test
    void disabledAccountRedirectsToFailureAndIssuesNoToken() throws Exception {
        Map<String, Object> attrs = new HashMap<>();
        attrs.put("sub", "g");
        attrs.put("email", "u@e.com");
        User disabled = User.builder().id(1L).email("u@e.com").username("u").accountStatus(AccountStatus.DEACTIVATED).build();
        when(authService.registerOrGetUser(any(), anyString(), any(), any())).thenReturn(disabled);

        OAuth2AuthenticationSuccessHandler handler = new OAuth2AuthenticationSuccessHandler(
            authService, "http://localhost:5173/auth/callback", "http://localhost:5173/auth/error");

        handler.onAuthenticationSuccess(request, response, authentication(attrs));

        verify(authService, never()).generateToken(any());
        verify(response).sendRedirect(argThat(url -> url.contains("error=account_disabled")));
    }

    @Test
    void missingEmailFails() {
        Map<String, Object> attrs = new HashMap<>();
        attrs.put("sub", "g"); // no email
        OAuth2AuthenticationSuccessHandler handler = new OAuth2AuthenticationSuccessHandler(
            authService, "http://localhost:5173/auth/callback", "http://localhost:5173/auth/error");
        org.junit.jupiter.api.Assertions.assertThrows(
            DuelCode_Backend.exception.OAuth2AuthenticationException.class,
            () -> handler.onAuthenticationSuccess(request, response, authentication(attrs)));
        verifyNoInteractions(authService);
    }
}
