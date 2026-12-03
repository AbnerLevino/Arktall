package com.arktall.shared.events;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Grava um evento de domínio na outbox (DEC-RH-56/68). {@code MANDATORY}: só dentro da transação da operação que o
 * gerou — se a operação for desfeita, o evento some junto; se for confirmada, o evento existe. O payload deve ter só
 * ids, datas e códigos (nunca dado pessoal).
 */
@Component
public class DomainEventPublisher {

    private final OutboxEventRepository repository;

    public DomainEventPublisher(OutboxEventRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public OutboxEvent publish(UUID companyId, String eventType, String aggregateType, UUID aggregateId,
                               Map<String, Object> payload) {
        return repository.save(new OutboxEvent(UUID.randomUUID(), companyId, eventType, aggregateType, aggregateId,
                payload, Instant.now()));
    }
}
