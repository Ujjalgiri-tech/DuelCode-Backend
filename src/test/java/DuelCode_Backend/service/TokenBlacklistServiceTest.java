package DuelCode_Backend.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TokenBlacklistServiceTest {

    private final TokenBlacklistService service = new TokenBlacklistService();

    @Test
    void revokedTokenIsReported() {
        service.revoke("jti", System.currentTimeMillis() + 10_000);
        assertTrue(service.isRevoked("jti"));
        assertFalse(service.isRevoked("other"));
        assertFalse(service.isRevoked(null));
    }

    @Test
    void expiredEntriesAreEvicted() {
        service.revoke("jti", System.currentTimeMillis() - 1);
        assertFalse(service.isRevoked("jti"), "already-expired revocation entries should not block");
    }
}
