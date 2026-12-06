package DuelCode_Backend.config;

import org.springframework.context.annotation.Configuration;

/**
 * OAuth2 Client configuration.
 *
 * <p>Provider registration (Google client id/secret, redirect-uri, scopes) is
 * bound automatically by Spring Boot from {@code spring.security.oauth2.client.*}.
 * Secrets come from environment variables (GOOGLE_CLIENT_ID / GOOGLE_CLIENT_SECRET)
 * and are never hardcoded. Google provider endpoints are built in
 * (CommonOAuth2Provider.GOOGLE); no OIDC discovery call is required at startup.
 *
 * <p>OAuth2 {@code state} validation is performed by Spring Security; requests
 * are stored in a secure server-side session (secure cookie settings in
 * application.properties). Custom user loading is
 * {@link DuelCode_Backend.service.CustomOAuth2UserService}.
 */
@Configuration
public class OAuth2Config {
    // No additional beans; Spring Boot auto-configures the OAuth2 client.
}
