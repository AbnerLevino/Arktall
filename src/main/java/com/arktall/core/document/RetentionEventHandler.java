package com.arktall.core.document;

import com.arktall.membership.membership.MembershipEvents;
import com.arktall.shared.events.DomainEventHandler;
import com.arktall.shared.events.OutboxEvent;
import org.springframework.stereotype.Component;

/**
 * Retenção reage aos marcos pela outbox (DEC-RH-68): desligamento dá data aos documentos "após o desligamento";
 * candidatura encerrada sem contratação passa tudo ao fim da finalidade. Idempotente.
 */
@Component
public class RetentionEventHandler implements DomainEventHandler {

    private final DocumentService documentService;

    public RetentionEventHandler(DocumentService documentService) {
        this.documentService = documentService;
    }

    @Override
    public boolean handles(String eventType) {
        return MembershipEvents.PERSON_TERMINATED.equals(eventType)
                || MembershipEvents.CANDIDACY_CLOSED.equals(eventType);
    }

    @Override
    public void handle(OutboxEvent event) {
        if (MembershipEvents.PERSON_TERMINATED.equals(event.getEventType())) {
            documentService.applyTermination(event.uuid("membershipId"), event.date("endDate"));
        } else {
            documentService.applyEndOfPurpose(event.uuid("membershipId"), event.date("endDate"));
        }
    }
}
