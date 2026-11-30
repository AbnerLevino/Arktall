package com.arktall.shared.events;

/**
 * Quem reage a eventos da outbox (ex.: retenção de documentos no desligamento; no futuro, tarefas de Acessos e o
 * mural). Roda numa transação própria por evento, com o RLS da empresa do evento ligado. Precisa ser idempotente:
 * o mesmo evento pode chegar de novo depois de uma falha.
 */
public interface DomainEventHandler {

    boolean handles(String eventType);

    void handle(OutboxEvent event);
}
