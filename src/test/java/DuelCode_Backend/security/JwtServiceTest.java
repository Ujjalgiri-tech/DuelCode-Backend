package DuelCode_Backend.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRET = "test-secret-test-secret-test-secret-test-secret-32bytes-min";
    private final JwtService jwtService = new JwtService(SECRET, 3_600_000);

    @Test
    void generatesAndValidatesToken() {
        String token = jwtService.generateToken("user@example.com", List.of("ROLE_USER"), 42L);
        assertNotNull(token);
        assertTrue(jwtService.isTokenValid(token));
        assertEquals("user@example.com", jwtService.extractUsername(token));
        assertEquals(42L, jwtService.extractUserId(token));
        assertEquals(List.of("ROLE_USER"), jwtService.extractRoles(token));
        assertNotNull(jwtService.extractJti(token));
        assertNotNull(jwtService.extractExpiration(token));
    }

    @Test
    void generatesUniqueJti() {
        String a = jwtService.generateToken("u", List.of(), null);
        String b = jwtService.generateToken("u", List.of(), null);
        assertNotEquals(jwtService.extractJti(a), jwtService.extractJti(b));
    }

    @Test
    void invalidSecretSignatureRejected() {
        String token = jwtService.generateToken("u@e.com", List.of("ROLE_USER"), 1L);
        JwtService other = new JwtService("another-secret-another-secret-another-32-bytes!", 3_600_000);
        assertFalse(other.isTokenValid(token));
    }

    @Test
    void malformedTokenRejected() {
        assertFalse(jwtService.isTokenValid("not.a.real.token"));
        assertFalse(jwtService.isTokenValid(""));
    }

    @Test
    void expiredTokenRejected() {
        JwtService shortLived = new JwtService(SECRET, -1000); // already expired
        String token = shortLived.generateToken("u@e.com", List.of(), 1L);
        assertFalse(shortLived.isTokenValid(token));
    }

    @Test
    void tamperedTokenRejected() {
        String token = jwtService.generateToken("u@e.com", List.of("ROLE_USER"), 1L);
        String tampered = token.substring(0, token.length() - 1) + (token.endsWith("a") ? "b" : "a");
        assertFalse(jwtService.isTokenValid(tampered));
    }

    @Test
    void tokenValidAgainstUserDetails() {
        var principal = User.withUsername("u@e.com").password("").authorities(new SimpleGrantedAuthority("ROLE_USER")).build();
        String token = jwtService.generateToken(principal);
        assertTrue(jwtService.isTokenValid(token, principal));
        assertEquals("u@e.com", jwtService.extractUsername(token));
        assertEquals(List.of("ROLE_USER"), jwtService.extractRoles(token));
    }
}
