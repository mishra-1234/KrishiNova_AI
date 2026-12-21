package com.krishinova.backend.security;

import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;

@Service
public class JwtService {

    private static final int MIN_SECRET_LENGTH_BYTES = 32;
    private static final int MIN_DISTINCT_CHARACTERS = 8;

    private final SecretKey signingKey;
    private final long expirationSeconds;

    @Autowired
    public JwtService(
            @Value("${app.jwt.secret:}") String jwtSecret,
            @Value("${app.jwt.expiration-seconds:86400}") long expirationSeconds,
            Environment environment) {
        String normalizedSecret = jwtSecret == null ? "" : jwtSecret.trim();
        if (normalizedSecret.isEmpty()) {
            throw new IllegalStateException(
                    "JWT_SECRET environment variable is required and must be at least 32 bytes long.");
        }

        byte[] keyBytes = normalizedSecret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < MIN_SECRET_LENGTH_BYTES) {
            throw new IllegalStateException("JWT secret must be at least 32 bytes long");
        }

        validateSecretStrength(normalizedSecret, environment);

        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.expirationSeconds = expirationSeconds;
    }

    public JwtService(String jwtSecret, long expirationSeconds) {
        this(jwtSecret, expirationSeconds, null);
    }

    private void validateSecretStrength(String secret, Environment environment) {
        String lower = secret.toLowerCase(Locale.ROOT);
        boolean devProfileActive = environment != null
                && Arrays.stream(environment.getActiveProfiles())
                        .anyMatch(profile -> "dev".equalsIgnoreCase(profile) || "local".equalsIgnoreCase(profile));

        if (lower.startsWith("your_")
                || lower.startsWith("replace_with_")
                || lower.contains("changeme")
                || (!devProfileActive && (lower.contains("devonlysecretkey") || lower.contains("localdevonly")))
                || secret.chars().distinct().count() < MIN_DISTINCT_CHARACTERS) {
            throw new IllegalStateException(
                    "JWT_SECRET is too weak or uses a placeholder/development default. Configure a strong random secret of at least 32 bytes.");
        }
    }

    public String generateToken(User user) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(expirationSeconds);

        return Jwts.builder()
                .subject(user.getEmail())
                .claim("userId", user.getId())
                .claim("email", user.getEmail())
                .claim("role", user.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(signingKey)
                .compact();
    }

    public Claims parseAndValidateClaims(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        String subject = claims.getSubject();
        String email = claims.get("email", String.class);
        Number userId = claims.get("userId", Number.class);
        String roleName = claims.get("role", String.class);

        if (subject == null || subject.isBlank()
                || email == null || email.isBlank()
                || !subject.equalsIgnoreCase(email)
                || userId == null
                || roleName == null || roleName.isBlank()) {
            throw new JwtException("JWT is missing required claims");
        }

        // Validate role claim maps to a known Role enum value
        Role.valueOf(roleName);
        return claims;
    }

    public String extractEmail(Claims claims) {
        return claims.getSubject();
    }

    public Long extractUserId(Claims claims) {
        return claims.get("userId", Number.class).longValue();
    }

    public Role extractRole(Claims claims) {
        return Role.valueOf(claims.get("role", String.class));
    }

    public long getExpirationSeconds() {
        return expirationSeconds;
    }
}
