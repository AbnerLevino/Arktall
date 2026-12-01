package com.arktall.identity.session;

import com.arktall.identity.session.exception.InvalidSessionException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

@Service
public class SessionService {

    private final SessionRepository sessionRepository;
    private final AccessTokenService accessTokenService;
    private final Duration refreshTokenTtl;
    private final SecureRandom secureRandom = new SecureRandom();

    public SessionService(
            SessionRepository sessionRepository,
            AccessTokenService accessTokenService,
            @Value("${arktall.session.refresh-token-ttl-days}") long refreshTokenTtlDays) {
        this.sessionRepository = sessionRepository;
        this.accessTokenService = accessTokenService;
        this.refreshTokenTtl = Duration.ofDays(refreshTokenTtlDays);
    }

    public IssuedSession open(UUID personId) {
        String rawRefreshToken = generateRawToken();
        Instant now = Instant.now();
        Session session = new Session(
                UUID.randomUUID(),
                personId,
                RefreshTokenHasher.hash(rawRefreshToken),
                now.plus(refreshTokenTtl),
                now);
        sessionRepository.save(session);
        String accessToken = accessTokenService.issue(personId);
        return new IssuedSession(accessToken, rawRefreshToken, session.getExpiresAt());
    }

    public String renew(String rawRefreshToken) {
        Session session = activeSessionFor(rawRefreshToken);
        return accessTokenService.issue(session.getPersonId());
    }

    public void revoke(String rawRefreshToken) {
        Session session = activeSessionFor(rawRefreshToken);
        session.revoke(Instant.now());
        sessionRepository.save(session);
    }

    private Session activeSessionFor(String rawRefreshToken) {
        Session session = sessionRepository.findByRefreshTokenHash(RefreshTokenHasher.hash(rawRefreshToken))
                .orElseThrow(InvalidSessionException::new);
        if (!session.isActive(Instant.now())) {
            throw new InvalidSessionException();
        }
        return session;
    }

    private String generateRawToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public record IssuedSession(String accessToken, String refreshToken, Instant refreshTokenExpiresAt) {
    }
}
