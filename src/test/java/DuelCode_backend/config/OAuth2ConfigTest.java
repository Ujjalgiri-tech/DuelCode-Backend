package DuelCode_backend.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;

import static org.junit.jupiter.api.Assertions.*;

class OAuth2ConfigTest {

    @Test
    void registersGoogleClientWhenCredentialsPresent() {
        OAuth2Config config = new OAuth2Config();
        ClientRegistrationRepository repo = config.clientRegistrationRepository(
            "client-id", "client-secret", "{baseUrl}/login/oauth2/code/google", false);
        ClientRegistration google = repo.findByRegistrationId("google");
        assertNotNull(google, "Google registration id must be 'google'");
        assertEquals("client-id", google.getClientId());
        assertEquals("https://accounts.google.com/o/oauth2/v2/auth", google.getProviderDetails().getAuthorizationUri());
        assertEquals("{baseUrl}/login/oauth2/code/google", google.getRedirectUri());
        assertTrue(google.getScopes().contains("email"));
    }

    @Test
    void missingCredentialsAreOptionalInDevButFailFastWhenRequired() {
        OAuth2Config config = new OAuth2Config();
        ClientRegistrationRepository empty = config.clientRegistrationRepository(
            "", "", "{baseUrl}/login/oauth2/code/google", false);
        assertNull(empty.findByRegistrationId("google"));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
            () -> config.clientRegistrationRepository("", "", "{baseUrl}/login/oauth2/code/google", true));
        assertTrue(ex.getMessage().contains("GOOGLE_CLIENT_ID"));
        assertTrue(ex.getMessage().contains("GOOGLE_CLIENT_SECRET"));
    }
}
