package com.example.marginsapi.security;

import com.example.marginsapi.config.JwtProperties;
import com.example.marginsapi.model.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JwtService {

    private final JwtProperties properties;

    public String generateAccessToken(User user) {
        // Short-lived tokens are used on every request, so they stay compact and fast to verify.
        return buildToken(user, properties.accessTokenTtl(), "access");
    }

    public String generateRefreshToken(User user) {
        // Refresh tokens live longer and are stored server-side in Redis so they can be rotated or revoked.
        return buildToken(user, properties.refreshTokenTtl(), "refresh");
    }

    public Long extractUserId(String token) {
        return Long.valueOf(parseClaims(token).getSubject());
    }

    public String extractTokenType(String token) {
        return parseClaims(token).get("typ", String.class);
    }

    public boolean isTokenValid(String token, String expectedType) {
        try {
            Claims claims = parseClaims(token);
            // We check type, issuer, and expiration together so a token is only accepted in the right context.
            return expectedType.equals(claims.get("typ", String.class))
                    && properties.issuer().equals(claims.getIssuer())
                    && claims.getExpiration().after(new Date());
        } catch (Exception ex) {
            return false;
        }
    }

    private String buildToken(User user, java.time.Duration ttl, String tokenType) {
        Instant now = Instant.now();
        Instant expiry = now.plus(ttl);
        // The subject is the user id, which makes lookup cheap and avoids embedding mutable profile data in the token.
        return Jwts.builder()
                .issuer(properties.issuer())
                .subject(String.valueOf(user.getId()))
                .id(UUID.randomUUID().toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .claim("email", user.getEmail())
                .claim("typ", tokenType)
                .signWith(secretKey(), Jwts.SIG.HS256)
                .compact();
    }

    private Claims parseClaims(String token) {
        // JJWT verifies the signature before exposing the claims, so parsing is the verification step.
        Jws<Claims> jws = Jwts.parser()
                .verifyWith(secretKey())
                .build()
                .parseSignedClaims(token);
        return jws.getPayload();
    }

    private SecretKey secretKey() {
        // The secret must be base64-encoded so it can be loaded safely from config and converted into a signing key.
        byte[] keyBytes = Decoders.BASE64.decode(properties.secret());
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
