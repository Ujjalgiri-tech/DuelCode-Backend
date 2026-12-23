package DuelCode_backend.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
 * <p>Google OAuth2 credentials are read from the backend root .env file
 * (loaded by Spring via spring.config.import=optional:file:.env[.properties])
 * as GOOGLE_CLIENT_ID / GOOGLE_CLIENT_SECRET. Values are never hardcoded and
 * never logged. Spring Boot's OAuth2ClientAutoConfiguration is excluded so the
 * registration is built here. When both values are present, registration id
 * "google" is registered (endpoints: /oauth2/authorization/google and
 * /login/oauth2/code/google). When values are missing the application still
 * starts in development, but a clear error is logged; set
 * GOOGLE_OAUTH_REQUIRED=true (oauth2.google.required) to fail fast instead.
 */
@Configuration
public class OAuth2Config {

    private static final Logger log = LoggerFactory.getLogger(OAuth2Config.class);

    @Bean
    @ConditionalOnMissingBean(ClientRegistrationRepository.class)
    public ClientRegistrationRepository clientRegistrationRepository(
            @Value("${spring.security.oauth2.client.registration.google.client-id:${GOOGLE_CLIENT_ID:}}") String clientId,
            @Value("${spring.security.oauth2.client.registration.google.client-secret:${GOOGLE_CLIENT_SECRET:}}") String clientSecret,
            @Value("${spring.security.oauth2.client.registration.google.redirect-uri:{baseUrl}/login/oauth2/code/google}") String redirectUri,
            @Value("${oauth2.google.required:false}") boolean required) {

        boolean missing = clientId == null || clientId.isBlank()
            || clientSecret == null || clientSecret.isBlank();
        if (missing) {
            String message = "Google OAuth2 is not configured: set GOOGLE_CLIENT_ID and "
                + "GOOGLE_CLIENT_SECRET in DuelCode_Backend/.env to enable /oauth2/authorization/google";
            if (required) {
                throw new IllegalStateException(message);
            }
            log.error(message);
            // Empty repository: app starts, but Google login is unavailable until configured.
            return registrationId -> null;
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
        log.info("Google OAuth2 client registration 'google' is configured (redirect-uri={})", redirectUri);
        return new InMemoryClientRegistrationRepository(List.of(google));
    }
}
