package DuelCode_Backend.service;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory JWT revocation blacklist used for logout / token invalidation.
 *
 * <p>JWTs are stateless and valid until expiry; logging out records the token's
 * JTI so subsequent requests with that token are rejected. Entries are evicted
 * lazily once they pass the token's expiration.
 *
 * <p>For production multi-node deployments, replace this with a distributed store
 * (e.g. Redis) with TTL equal to token expiration. (Not a hard line; horizontal
 * scaling requires shared state.)
 */
@Service
public class TokenBlacklistService {

    private final Map<String, Long> blacklistedJti = new ConcurrentHashMap<>();

    /** Revokes a token by recording its JTI until it would naturally expire. */
    public void revoke(String jti, long expiresAtMs) {
        if (jti != null) {
            blacklistedJti.put(jti, expiresAtMs);
        }
    }

    /** Returns true if the JTI has been revoked. Evicts expired entries lazily. */
    public boolean isRevoked(String jti) {
        if (jti == null) {
            return false;
        }
        Long expiresAt = blacklistedJti.get(jti);
        if (expiresAt == null) {
            return false;
        }
        if (System.currentTimeMillis() > expiresAt) {
            blacklistedJti.remove(jti);
            return false;
        }
        return true;
    }

    public int size() {
        return blacklistedJti.size();
    }
}
