package DuelCode_Backend.service;

import java.util.HashMap;
import java.util.Map;

import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

/**
 * Loads authenticated user attributes from Google after a successful OAuth2 login.
 *
 * <p>Retrieves Google ID ({@code sub}), name, email, profile picture
 * ({@code picture}). These are consumed by
 * {@link DuelCode_Backend.security.OAuth2AuthenticationSuccessHandler} to register
 * or authenticate the user and issue a JWT. No OAuth tokens or secrets are stored.
 * OAuth2 {@code state} is validated by Spring Security before this is invoked.
 */
@Service
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oAuth2User = super.loadUser(userRequest);
        return normalize(oAuth2User, userRequest);
    }

    /** Normalizes Google attributes; ensures stable "sub"; preserves name-attribute key. */
    protected OAuth2User normalize(OAuth2User oAuth2User, OAuth2UserRequest userRequest) {
        Map<String, Object> attributes = new HashMap<>(oAuth2User.getAttributes());

        // Ensure the stable Google ID is available under "sub" (Google subject claim).
        Object sub = attributes.get("sub");
        if (sub == null) {
            sub = attributes.get("id");
            if (sub != null) {
                attributes.put("sub", sub);
            }
        }

        String nameAttributeKey = userRequest.getClientRegistration()
            .getProviderDetails().getUserInfoEndpoint().getUserNameAttributeName();
        if (nameAttributeKey == null || !attributes.containsKey(nameAttributeKey)) {
            nameAttributeKey = attributes.containsKey("sub") ? "sub" : oAuth2User.getName();
        }

        return new DefaultOAuth2User(oAuth2User.getAuthorities(), attributes, nameAttributeKey);
    }
}
