package DuelCode_backend.security;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Short-lived, single-use handoff codes for the OAuth2 login redirect.
 *
 * <p>The backend never puts the long-lived DuelCode JWT in a redirect URL.
 * Instead it issues a cryptographically random code (256 bits, URL-safe
 * base64) that expires after 60 seconds and can be exchanged exactly once via
 * POST /api/auth/oauth2/exchange. Replay attempts fail because the code is
 * removed atomically on first consumption.
 */
@Component
public class OAuth2HandoffService {

    private static final Duration TTL = Duration.ofSeconds(60);
    private static final int MAX_ENTRIES = 2000;

    private record Entry(String jwt, Instant expiresAt) {}

    private final SecureRandom secureRandom = new SecureRandom();
    private final Map<String, Entry> codes = new ConcurrentHashMap<>();

    public String create(String jwt) {
        purgeExpired();
        if (codes.size() >= MAX_ENTRIES) {
            // Drop oldest entries to keep memory bounded under abuse.
            codes.clear();
        }
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        String code = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        codes.put(code, new Entry(jwt, Instant.now().plus(TTL)));
        return code;
    }

    /** Returns the JWT for a valid code, or null. A code is valid only once. */
    public String consume(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        Entry entry = codes.remove(code.trim());
        if (entry == null) {
            return null;
        }
        if (Instant.now().isAfter(entry.expiresAt())) {
            return null;
        }
        return entry.jwt();
    }

    private void purgeExpired() {
        Instant now = Instant.now();
        codes.entrySet().removeIf(e -> now.isAfter(e.getValue().expiresAt()));
    }
}
