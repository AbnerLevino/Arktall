package com.arktall.rh.identity.session;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Component
public class AccessTokenService {

    private final SecretKey signingKey;
    private final Duration accessTokenTtl;

    public AccessTokenService(
            @Value("${arktall.jwt.secret}") String secret,
            @Value("${arktall.jwt.access-token-ttl-minutes}") long accessTokenTtlMinutes) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTokenTtl = Duration.ofMinutes(accessTokenTtlMinutes);
    }

    public String issue(UUID personId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(personId.toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessTokenTtl)))
                .signWith(signingKey)
                .compact();
    }

    public UUID parseSubject(String accessToken) {
        String subject = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(accessToken)
                .getPayload()
                .getSubject();
        return UUID.fromString(subject);
    }
}
