package com.arktall.shared.events;

import com.arktall.company.company.Company;
import com.arktall.company.company.CompanyRepository;
import com.arktall.identity.person.Person;
import com.arktall.identity.person.PersonRepository;
import com.arktall.membership.contract.ContractTerms;
import com.arktall.membership.membership.EndReason;
import com.arktall.membership.membership.Membership;
import com.arktall.membership.membership.MembershipEvents;
import com.arktall.membership.membership.MembershipRole;
import com.arktall.membership.membership.MembershipService;
import com.arktall.support.PostgresTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Outbox (DEC-RH-56/68) contra o Postgres real: atomicidade com a operação, worker por empresa, falha isolada. */
@Import(OutboxIntegrationTest.Handlers.class)
class OutboxIntegrationTest extends PostgresTestBase {

    @Autowired
    private MembershipService membershipService;
    @Autowired
    private OutboxEventRepository repository;
    @Autowired
    private OutboxProcessor processor;
    @Autowired
    private CompanyRepository companyRepository;
    @Autowired
    private PersonRepository personRepository;
    @Autowired
    private Handlers handlers;

    @Test
    void operationWritesItsEventInTheSameTransactionAndRollbackRemovesIt() {
        UUID companyId = newCompany();
        Membership hired = inCompany(companyId, () -> membershipService.hireEmployee(newPerson(), companyId,
                MembershipRole.MEMBER, null, LocalDate.of(2026, 12, 7), ContractTerms.clt("Dev", null, null), null));

        List<OutboxEvent> events = inCompany(companyId, () -> repository.findByAggregateIdOrderByOccurredAtAsc(
                hired.getId()));
        assertThat(events).extracting(OutboxEvent::getEventType).containsExactly(MembershipEvents.PERSON_HIRED);
        assertThat(events.get(0).getPayload()).containsEntry("accessDueDate", "2026-12-06")
                .containsEntry("employmentType", "CLT").doesNotContainKey("email");

        // operação desfeita (motivo inválido para o tipo, depois de já ter publicado nada) → nenhum evento a mais
        assertThatThrownBy(() -> inCompany(companyId, () -> membershipService.terminate(companyId, hired.getId(),
                LocalDate.of(2026, 12, 20), EndReason.CONTRACT_END))).isInstanceOf(RuntimeException.class);
        // rollback explícito depois de publicar: o evento some junto
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            entityManager.createNativeQuery("select set_config('app.current_company_id', :c, true)")
                    .setParameter("c", companyId.toString()).getSingleResult();
            membershipService.changeRole(companyId, hired.getId(), MembershipRole.HR);
            status.setRollbackOnly();
        });
        assertThat(inCompany(companyId, () -> repository.findByAggregateIdOrderByOccurredAtAsc(hired.getId())))
                .hasSize(1);
    }

    @Test
    void workerProcessesPerCompanyAndAFailingHandlerKeepsTheEventForRetry() {
        UUID companyId = newCompany();
        Membership hired = inCompany(companyId, () -> membershipService.hireEmployee(newPerson(), companyId,
                MembershipRole.MEMBER, null, LocalDate.now(), ContractTerms.clt("Dev", null, null), null));
        inCompany(companyId, () -> membershipService.changeRole(companyId, hired.getId(), MembershipRole.MANAGER));

        processor.processCompany(companyId);

        List<OutboxEvent> events = inCompany(companyId, () -> repository.findByAggregateIdOrderByOccurredAtAsc(
                hired.getId()));
        OutboxEvent hiredEvent = events.get(0);
        OutboxEvent roleEvent = events.get(1);
        assertThat(hiredEvent.getProcessedAt()).isNotNull();
        assertThat(handlers.seen).contains(hiredEvent.getId());
        // o handler de teste falha em RoleChanged: o evento fica pendente, com erro e nova tentativa agendada
        assertThat(roleEvent.getProcessedAt()).isNull();
        assertThat(roleEvent.getAttempts()).isEqualTo(1);
        assertThat(roleEvent.getLastError()).contains("IllegalStateException");
    }

    private UUID newCompany() {
        return companyRepository.save(new Company(UUID.randomUUID(), "Empresa", null,
                UUID.randomUUID().toString().substring(0, 18), Instant.now())).getId();
    }

    private UUID newPerson() {
        return personRepository.save(new Person(UUID.randomUUID(), UUID.randomUUID() + "@example.com", "hash",
                Instant.now())).getId();
    }

    @TestConfiguration
    static class Handlers implements DomainEventHandler {

        final List<UUID> seen = new CopyOnWriteArrayList<>();

        @Override
        public boolean handles(String eventType) {
            return true;
        }

        @Override
        public void handle(OutboxEvent event) {
            if (event.getEventType().equals(MembershipEvents.ROLE_CHANGED)) {
                throw new IllegalStateException("falha de teste");
            }
            seen.add(event.getId());
        }
    }
}
