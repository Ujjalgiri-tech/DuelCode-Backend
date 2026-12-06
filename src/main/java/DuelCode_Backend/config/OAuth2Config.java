package DuelCode_Backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;

import java.util.List;

/**
 * OAuth2 Client configuration.
 *
 * <p>Google OAuth2 is OPTIONAL. Application startup does NOT require
 * GOOGLE_CLIENT_ID / GOOGLE_CLIENT_SECRET. When both are provided, a Google
 * registration (registrationId "google", CommonOAuth2Provider.GOOGLE endpoints)
 * is created; otherwise an empty repository is used and Google login is simply
 * unavailable. Secrets come from environment variables and are never hardcoded
 * or exposed to the frontend. OAuth2 `state` validation is handled by Spring
 * Security; user loading is {@link DuelCode_Backend.service.CustomOAuth2UserService}.
 */
@Configuration
public class OAuth2Config {

    @Bean
    @ConditionalOnMissingBean(ClientRegistrationRepository.class)
    public ClientRegistrationRepository clientRegistrationRepository(
            @Value("${spring.security.oauth2.client.registration.google.client-id:${GOOGLE_CLIENT_ID:}}") String clientId,
            @Value("${spring.security.oauth2.client.registration.google.client-secret:${GOOGLE_CLIENT_SECRET:}}") String clientSecret,
            @Value("${spring.security.oauth2.client.registration.google.redirect-uri:{baseUrl}/login/oauth2/code/google}") String redirectUri) {

        if (clientId == null || clientId.isBlank() || clientSecret == null || clientSecret.isBlank()) {
            // OAuth2 optional: no Google registration; app starts without it.
            return registrationId -> null; // no Google registration; app starts without OAuth2 creds
        }

        ClientRegistration google = ClientRegistration.withRegistrationId("google")
            .clientId(clientId)
            .clientSecret(clientSecret)
            .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
            .redirectUri(redirectUri)
            .scope("openid", "profile", "email")
            .authorizationUri("https://accounts.google.com/o/oauth2/v2/auth")
            .tokenUri("https://oauth2.googleapis.com/token")
            .userInfoUri("https://openidconnect.googleapis.com/v1/userinfo")
            .userNameAttributeName("sub")
            .jwkSetUri("https://www.googleapis.com/oauth2/v3/certs")
            .clientName("Google")
            .build();
        return new InMemoryClientRegistrationRepository(List.of(google));
    }
}

