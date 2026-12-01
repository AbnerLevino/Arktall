package com.arktall.identity.session;

import com.arktall.identity.session.exception.InvalidSessionException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SessionServiceTest {

    private final SessionRepository sessionRepository = mock(SessionRepository.class);
    private final AccessTokenService accessTokenService =
            new AccessTokenService("dev-only-secret-change-me-dev-only-secret-change-me", 15);
    private final SessionService sessionService =
            new SessionService(sessionRepository, accessTokenService, 30);

    @Test
    void opensSessionAndIssuesAccessToken() {
        when(sessionRepository.save(any(Session.class))).thenAnswer(invocation -> invocation.getArgument(0));
        UUID personId = UUID.randomUUID();

        SessionService.IssuedSession issued = sessionService.open(personId);

        assertThat(issued.accessToken()).isNotBlank();
        assertThat(issued.refreshToken()).isNotBlank();
        assertThat(accessTokenService.parseSubject(issued.accessToken())).isEqualTo(personId);
        verify(sessionRepository).save(any(Session.class));
    }

    @Test
    void renewRejectsRevokedSession() {
        UUID personId = UUID.randomUUID();
        Session session = new Session(UUID.randomUUID(), personId, "any-hash",
                Instant.now().plusSeconds(3600), Instant.now());
        session.revoke(Instant.now());
        when(sessionRepository.findByRefreshTokenHash(any())).thenReturn(Optional.of(session));

        assertThatThrownBy(() -> sessionService.renew("raw-token"))
                .isInstanceOf(InvalidSessionException.class);
    }

    @Test
    void renewRejectsUnknownToken() {
        when(sessionRepository.findByRefreshTokenHash(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sessionService.renew("raw-token"))
                .isInstanceOf(InvalidSessionException.class);
    }
}
