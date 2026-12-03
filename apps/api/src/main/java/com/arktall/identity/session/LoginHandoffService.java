package com.arktall.identity.session;

import com.arktall.identity.session.exception.InvalidLoginHandoffException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

/**
 * Leva o login do Google/Microsoft até as telas sem token na URL (DEC-RH-81): o backend emite um código de uso único
 * (1 minuto) e redireciona para as telas com ele; as telas trocam o código pela sessão do Arktall.
 */
@Service
public class LoginHandoffService {

    static final Duration TTL = Duration.ofMinutes(1);

    private final LoginHandoffRepository repository;
    private final SessionService sessionService;
    private final SecureRandom secureRandom = new SecureRandom();

    public LoginHandoffService(LoginHandoffRepository repository, SessionService sessionService) {
        this.repository = repository;
        this.sessionService = sessionService;
    }

    /** Devolve o código em claro (só existe no redirecionamento); guarda o hash. */
    @Transactional
    public String issue(UUID personId) {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        String code = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant now = Instant.now();
        repository.save(new LoginHandoff(UUID.randomUUID(), personId, RefreshTokenHasher.hash(code), now.plus(TTL), now));
        return code;
    }

    /** Troca o código pela sessão; o código morre na primeira troca. */
    @Transactional(noRollbackFor = InvalidLoginHandoffException.class)
    public SessionService.IssuedSession redeem(String code) {
        Instant now = Instant.now();
        LoginHandoff handoff = repository.findByCodeHash(RefreshTokenHasher.hash(code))
                .filter(h -> h.isUsable(now))
                .orElseThrow(InvalidLoginHandoffException::new);
        handoff.markUsed(now);
        return sessionService.open(handoff.getPersonId());
    }
}
