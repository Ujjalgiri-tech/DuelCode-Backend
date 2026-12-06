package DuelCode_Backend.service;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CustomOAuth2UserServiceTest {

    private OAuth2UserRequest request(String userNameAttribute) {
        ClientRegistration reg = ClientRegistration.withRegistrationId("google")
            .clientId("c").clientSecret("s")
            .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
            .redirectUri("http://localhost/login/oauth2/code/google")
            .authorizationUri("https://accounts.google.com/o/oauth2/v2/auth")
            .tokenUri("https://oauth2.googleapis.com/token")
            .userInfoUri("https://openidconnect.googleapis.com/v1/userinfo")
            .userNameAttributeName(userNameAttribute).scope("openid").build();
        OAuth2AccessToken token = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, "t", Instant.now(), Instant.now().plusSeconds(60));
        return new OAuth2UserRequest(reg, token);
    }

    @Test
    void retainsGoogleAttributesAndSub() {
        Map<String, Object> attrs = new HashMap<>();
        attrs.put("sub", "google-id");
        attrs.put("name", "N");
        attrs.put("email", "e@e.com");
        attrs.put("picture", "pic");
        OAuth2User google = new DefaultOAuth2User(AuthorityUtils.NO_AUTHORITIES, attrs, "sub");

        CustomOAuth2UserService svc = new CustomOAuth2UserService();
        OAuth2User result = svc.normalize(google, request("sub"));

        assertEquals("google-id", result.getAttribute("sub"));
        assertEquals("e@e.com", result.getAttribute("email"));
        assertEquals("N", result.getAttribute("name"));
        assertEquals("pic", result.getAttribute("picture"));
        assertEquals("google-id", result.getName());
    }

    @Test
    void mapsIdToSubWhenSubMissing() {
        Map<String, Object> attrs = new HashMap<>();
        attrs.put("id", "id-as-sub");
        attrs.put("name", "N");
        OAuth2User google = new DefaultOAuth2User(AuthorityUtils.NO_AUTHORITIES, attrs, "name");

        CustomOAuth2UserService svc = new CustomOAuth2UserService();
        OAuth2User result = svc.normalize(google, request("name"));

        assertEquals("id-as-sub", result.getAttribute("sub"));
    }
}
