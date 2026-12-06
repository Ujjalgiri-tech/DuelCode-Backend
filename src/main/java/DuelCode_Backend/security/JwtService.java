package DuelCode_Backend.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * JWT helper built on JJWT. Produces signed (HS256) access tokens.
 *
 * <p>Signing secret loaded from {@code JWT_SECRET} ({@code jwt.secret}); never
 * hardcoded or exposed. Expiration configurable via {@code jwt.expiration-ms}.
 * Each token has a unique {@code jti} so it can be revoked on logout.
 */
@Component
public class JwtService {

    private final SecretKey key;
    private final long expirationMs;

    public JwtService(@Value("${jwt.secret}") String secret,
                      @Value("${jwt.expiration-ms:86400000}") long expirationMs) {
        this.expirationMs = expirationMs;
        this.key = buildKey(secret);
    }

    private SecretKey buildKey(String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                "jwt.secret (JWT_SECRET) must be set to a strong random value of at least 32 bytes");
        }
        byte[] keyBytes;
        try {
            keyBytes = java.util.Base64.getDecoder().decode(secret);
        } catch (IllegalArgumentException e) {
            // Not base64: use raw UTF-8 bytes.
            keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        }
        if (keyBytes.length < 32) {
            byte[] padded = new byte[32];
            for (int i = 0; i < padded.length; i++) {
                padded[i] = keyBytes[i % keyBytes.length];
            }
            keyBytes = padded;
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateToken(UserDetails userDetails) {
        List<String> roles = userDetails.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority).collect(Collectors.toList());
        return buildToken(userDetails.getUsername(), roles, null, expirationMs);
    }

    public String generateToken(String username, List<String> roles) {
        return buildToken(username, roles, null, expirationMs);
    }

    public String generateToken(String username, List<String> roles, Long userId) {
        return buildToken(username, roles, userId, expirationMs);
    }

    public String generateToken(String username, List<String> roles, Long userId, long ttlMs) {
        return buildToken(username, roles, userId, ttlMs);
    }

    private String buildToken(String username, List<String> roles, Long userId, long ttl) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + ttl);
        io.jsonwebtoken.JwtBuilder builder = Jwts.builder()
            .subject(username)
            .id(UUID.randomUUID().toString())
            .claim("roles", roles == null ? List.of() : roles)
            .issuedAt(now)
            .expiration(expiry)
            .signWith(key);
        if (userId != null) {
            builder.claim("userId", userId);
        }
        return builder.compact();
    }

    public String extractJti(String token) {
        return extractClaim(token, Claims::getId);
    }

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    public List<String> extractRoles(String token) {
        Object roles = extractClaim(token, claims -> claims.get("roles"));
        if (roles instanceof List<?> list) {
            return list.stream().map(Object::toString).collect(Collectors.toList());
        }
        return List.of();
    }

    public Long extractUserId(String token) {
        Object id = extractClaim(token, claims -> claims.get("userId"));
        return (id instanceof Number n) ? n.longValue() : null;
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        return claimsResolver.apply(extractAllClaims(token));
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }

    public boolean isTokenValid(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        return username != null && username.equals(userDetails.getUsername()) && !isTokenExpired(token);
    }

    public boolean isTokenValid(String token) {
        try {
            extractAllClaims(token);
            return !isTokenExpired(token);
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    public long getExpirationMs() {
        return expirationMs;
    }
}
