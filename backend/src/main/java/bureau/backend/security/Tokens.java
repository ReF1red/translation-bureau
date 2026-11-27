package bureau.backend.security;

import bureau.backend.domain.StaffAccount;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Component
public class Tokens {
    public static final Duration ACCESS_LIFETIME = Duration.ofMinutes(15);
    public static final Duration REFRESH_LIFETIME = Duration.ofDays(14);
    private static final String ISSUER = "translation-bureau";
    private final SecureRandom random = new SecureRandom();
    private final SecretKey signingKey;

    public Tokens(@Value("${JWT_SECRET_BASE64}") String secret) {
        signingKey = Keys.hmacShaKeyFor(Base64.getDecoder().decode(secret));
    }

    public String access(StaffAccount user) {
        Instant now = Instant.now();
        return Jwts.builder().issuer(ISSUER).subject(user.getId().toString())
                .id(UUID.randomUUID().toString()).claim("ver", user.getPasswordVersion())
                .issuedAt(Date.from(now)).expiration(Date.from(now.plus(ACCESS_LIFETIME)))
                .signWith(signingKey).compact();
    }

    public Claims parse(String token) {
        return Jwts.parser().verifyWith(signingKey).requireIssuer(ISSUER).build()
                .parseSignedClaims(token).getPayload();
    }

    public String newRefresh() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
