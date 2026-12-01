package com.arktall.membership.contract;

import com.arktall.company.Company;
import com.arktall.company.CompanyRepository;
import com.arktall.identity.person.Person;
import com.arktall.identity.person.PersonRepository;
import com.arktall.membership.EndReason;
import com.arktall.membership.Membership;
import com.arktall.membership.MembershipRole;
import com.arktall.membership.MembershipService;
import com.arktall.membership.contract.exception.InvalidContractException;
import com.arktall.support.PostgresTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Passo 0.8 contra o Postgres real: vigências (RI-16), troca (RA-14), matriz e prazo pelos CHECKs da V10. */
class ContractIntegrationTest extends PostgresTestBase {

    @Autowired
    private MembershipService membershipService;
    @Autowired
    private ContractService contractService;
    @Autowired
    private CompanyRepository companyRepository;
    @Autowired
    private PersonRepository personRepository;

    @Test
    void contractChangeClosesPreviousTermTheDayBeforeInTheSameMembership() {
        UUID companyId = newCompany();
        LocalDate start = LocalDate.of(2026, 1, 5);
        Membership membership = inCompany(companyId, () -> membershipService.hireEmployee(newPerson(), companyId,
                MembershipRole.MEMBER, null, start, new ContractTerms(EmploymentType.CLT_TRIAL, "Dev",
                        new BigDecimal("6000.00"), new BigDecimal("40"), null, start.plusDays(89)), null));

        inCompany(companyId, () -> membershipService.changeContract(companyId, membership.getId(),
                ContractTerms.clt("Dev Pleno", new BigDecimal("7000.00"), new BigDecimal("40")),
                start.plusDays(90), null));

        List<EmploymentContract> history = inCompany(companyId, () -> contractService.history(membership.getId()));
        assertThat(history).hasSize(2);
        assertThat(history.get(0).getValidTo()).isEqualTo(start.plusDays(89));
        assertThat(history.get(0).getEndReason()).isEqualTo(EndReason.CONTRACT_CHANGE);
        assertThat(history.get(1).getEmploymentType()).isEqualTo(EmploymentType.CLT);
        assertThat(history.get(1).isCurrent()).isTrue();
    }

    @Test
    void terminationChecksTheMatrixAndClosesTheContract() {
        UUID companyId = newCompany();
        LocalDate start = LocalDate.of(2026, 2, 2);
        Membership intern = inCompany(companyId, () -> membershipService.hireEmployee(newPerson(), companyId,
                MembershipRole.MEMBER, null, start, new ContractTerms(EmploymentType.INTERN, "Estágio",
                        new BigDecimal("1800"), new BigDecimal("30"), null, start.plusYears(1)), null));

        assertThatThrownBy(() -> inCompany(companyId, () -> membershipService.terminate(companyId, intern.getId(),
                start.plusMonths(3), EndReason.DISMISSAL_WITH_CAUSE)))
                .isInstanceOf(InvalidContractException.class);

        inCompany(companyId, () -> membershipService.terminate(companyId, intern.getId(), start.plusMonths(3),
                EndReason.CONTRACT_END));
        EmploymentContract closed = inCompany(companyId, () -> contractService.history(intern.getId()).get(0));
        assertThat(closed.getEndReason()).isEqualTo(EndReason.CONTRACT_END);
        assertThat(closed.getValidTo()).isEqualTo(start.plusMonths(3));
    }

    @Test
    void databaseRejectsOverlapAndForbiddenReasonEvenBypassingTheService() {
        UUID companyId = newCompany();
        LocalDate start = LocalDate.of(2026, 3, 2);
        Membership membership = inCompany(companyId, () -> membershipService.hireEmployee(newPerson(), companyId,
                MembershipRole.MEMBER, null, start, ContractTerms.clt("Dev", BigDecimal.TEN, BigDecimal.TEN), null));

        assertThatThrownBy(() -> inCompany(companyId, () -> entityManager.createNativeQuery("""
                insert into employment_contract (id, company_id, membership_id, employment_type, valid_from,
                    created_at) values (gen_random_uuid(), :c, :m, 'CLT', :d, now())""")
                .setParameter("c", companyId).setParameter("m", membership.getId())
                .setParameter("d", start.plusDays(10)).executeUpdate()))
                .hasMessageContaining("ex_employment_contract_overlap");

        assertThatThrownBy(() -> inCompany(companyId, () -> entityManager.createNativeQuery("""
                update employment_contract set valid_to = :d, end_reason = 'CONTRACT_END'
                where membership_id = :m""")
                .setParameter("m", membership.getId()).setParameter("d", start.plusDays(10)).executeUpdate()))
                .hasMessageContaining("employment_contract_check");
    }

    @Test
    void contractsAreIsolatedByRls() {
        UUID companyId = newCompany();
        inCompany(companyId, () -> membershipService.hireEmployee(newPerson(), companyId, MembershipRole.MEMBER,
                null, LocalDate.now(), ContractTerms.clt("Dev", null, null), null));

        assertThat(inCompany(newCompany(), () -> entityManager
                .createNativeQuery("select count(*) from employment_contract").getSingleResult()))
                .isEqualTo(0L);
    }

    private UUID newCompany() {
        return companyRepository.save(new Company(UUID.randomUUID(), "Empresa", null,
                UUID.randomUUID().toString().substring(0, 18), Instant.now())).getId();
    }

    private UUID newPerson() {
        return personRepository.save(new Person(UUID.randomUUID(), UUID.randomUUID() + "@example.com", "hash",
                Instant.now())).getId();
    }
}
