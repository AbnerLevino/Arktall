package com.arktall.shared.events;

import com.arktall.shared.tenancy.CompanyScopedRunner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Worker da outbox: empresa por empresa (DEC-RH-68), cada evento na sua transação. Falha de um handler não derruba
 * os outros eventos nem as outras empresas: o evento fica com o erro e volta mais tarde (até {@link #MAX_ATTEMPTS}).
 * Evento sem handler é marcado como processado — fica guardado como histórico (base do mural, futuro).
 */
@Component
public class OutboxProcessor {

    static final int MAX_ATTEMPTS = 10;
    private static final int BATCH = 100;
    private static final Logger log = LoggerFactory.getLogger(OutboxProcessor.class);

    private final OutboxEventRepository repository;
    private final List<DomainEventHandler> handlers;
    private final CompanyScopedRunner runner;

    public OutboxProcessor(OutboxEventRepository repository, List<DomainEventHandler> handlers,
                           CompanyScopedRunner runner) {
        this.repository = repository;
        this.handlers = handlers;
        this.runner = runner;
    }

    /** Processa os eventos pendentes de todas as empresas. Devolve quantos foram processados com sucesso. */
    public int processAll() {
        int[] processed = {0};
        runner.forEachCompany(companyId -> processed[0] += processCompany(companyId));
        return processed[0];
    }

    public int processCompany(UUID companyId) {
        List<UUID> pending = runner.inCompany(companyId, () -> repository
                .findByProcessedAtIsNullAndNextAttemptAtLessThanEqualAndAttemptsLessThanOrderByOccurredAtAsc(
                        Instant.now(), MAX_ATTEMPTS, Limit.of(BATCH))
                .stream().map(OutboxEvent::getId).toList());
        int ok = 0;
        for (UUID eventId : pending) {
            try {
                runner.inCompany(companyId, () -> {
                    OutboxEvent event = repository.findById(eventId).orElseThrow();
                    handlers.stream().filter(h -> h.handles(event.getEventType())).forEach(h -> h.handle(event));
                    event.markProcessed(Instant.now());
                    repository.save(event);
                });
                ok++;
            } catch (RuntimeException ex) {
                log.warn("Falha ao processar o evento {} da outbox: {}", eventId, ex.getClass().getSimpleName());
                runner.inCompany(companyId, () -> repository.findById(eventId).ifPresent(event -> {
                    event.markFailed(ex.getClass().getSimpleName() + ": " + ex.getMessage(), Instant.now());
                    repository.save(event);
                }));
            }
        }
        return ok;
    }
}
