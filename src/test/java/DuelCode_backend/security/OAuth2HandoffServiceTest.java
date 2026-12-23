package DuelCode_backend.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OAuth2HandoffServiceTest {

    @Test
    void codeIsSingleUseAndReturnsJwt() {
        OAuth2HandoffService service = new OAuth2HandoffService();
        String code = service.create("jwt-value");
        assertNotNull(code);
        assertTrue(code.length() >= 40, "handoff code must be cryptographically strong");
        assertEquals("jwt-value", service.consume(code));
        assertNull(service.consume(code), "replayed handoff code must be rejected");
    }

    @Test
    void invalidCodeReturnsNull() {
        OAuth2HandoffService service = new OAuth2HandoffService();
        assertNull(service.consume("not-a-real-code"));
        assertNull(service.consume(null));
        assertNull(service.consume(""));
    }
}
