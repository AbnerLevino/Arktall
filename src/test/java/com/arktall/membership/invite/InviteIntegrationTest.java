package com.arktall.membership.invite;

import com.arktall.company.Company;
import com.arktall.company.CompanyRepository;
import com.arktall.identity.person.Person;
import com.arktall.identity.person.PersonRepository;
import com.arktall.identity.session.AccessTokenService;
import com.arktall.membership.Membership;
import com.arktall.membership.MembershipRole;
import com.arktall.membership.MembershipService;
import com.arktall.membership.contract.ContractTerms;
import com.arktall.membership.invite.exception.InviteEmailMismatchException;
import com.arktall.membership.invite.exception.InviteNotValidException;
import com.arktall.support.PostgresTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Convite por link (DEC-RH-67) contra o Postgres real: token com empresa embutida, RLS, e-mail, validade. */
class InviteIntegrationTest extends PostgresTestBase {

    @Autowired
    private InviteService inviteService;
    @Autowired
    private MembershipService membershipService;
    @Autowired
    private CompanyRepository companyRepository;
    @Autowired
    private PersonRepository personRepository;
    @Autowired
    private AccessTokenService accessTokenService;
    @Autowired
    private MockMvc mockMvc;

    @Test
    void previewOverHttpAndAcceptIsAllOrNothing() throws Exception {
        Setup s = setup();
        Person invitee = person(s.email);
        InviteService.IssuedInvite issued = issue(s);
        assertThat(issued.link()).endsWith("/convite/" + issued.token());

        mockMvc.perform(post("/api/invites/preview").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + issued.token() + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.companyName").value("Arktall Teste"))
                .andExpect(jsonPath("$.inviteeName").value("Beatriz"))
                .andExpect(jsonPath("$.maskedEmail").value(s.email.charAt(0) + "***@example.com"));

        // o subject deste teste não é uma admissão real: o módulo de admissão recusa no aceite, e a transação
        // inteira é desfeita — nenhum vínculo CANDIDATE órfão fica para trás e o convite continua válido.
        // (O caminho feliz do aceite é coberto pelos testes de admissão.)
        mockMvc.perform(post("/api/invites/accept").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + accessTokenService.issue(invitee.getId()))
                        .content("{\"token\":\"" + issued.token() + "\"}"))
                .andExpect(status().isNotFound());
        Long memberships = inCompany(s.companyId, () -> (Long) entityManager
                .createQuery("select count(m) from Membership m where m.personId = :p")
                .setParameter("p", invitee.getId()).getSingleResult());
        assertThat(memberships).isZero();
        assertThat(inviteService.preview(issued.token()).inviteeName()).isEqualTo("Beatriz");
    }

    @Test
    void onlyTheInvitedEmailCanAccept() {
        Setup s = setup();
        Person someoneElse = person(UUID.randomUUID() + "@example.com");
        InviteService.IssuedInvite issued = issue(s);

        assertThatThrownBy(() -> inviteService.accept(issued.token(), someoneElse.getId()))
                .isInstanceOf(InviteEmailMismatchException.class);
    }

    @Test
    void reissuingRevokesThePreviousLinkAndExpiredOrForgedTokensAreRejected() {
        Setup s = setup();
        Person invitee = person(s.email);
        InviteService.IssuedInvite first = issue(s);
        InviteService.IssuedInvite second = issue(s);

        assertThatThrownBy(() -> inviteService.preview(first.token())).isInstanceOf(InviteNotValidException.class);
        assertThat(inviteService.preview(second.token()).companyName()).isEqualTo("Arktall Teste");

        // token com outra empresa embutida não encontra nada (RLS da outra empresa)
        String forged = InviteToken.generate(UUID.randomUUID());
        assertThatThrownBy(() -> inviteService.preview(forged)).isInstanceOf(InviteNotValidException.class);
        assertThatThrownBy(() -> inviteService.preview("lixo")).isInstanceOf(InviteNotValidException.class);

        inCompany(s.companyId, () -> entityManager.createNativeQuery(
                        "update company_invite set created_at = now() - interval '20 days', "
                                + "expires_at = now() - interval '1 day' where id = :id")
                .setParameter("id", second.invite().getId()).executeUpdate());
        assertThatThrownBy(() -> inviteService.accept(second.token(), invitee.getId()))
                .isInstanceOf(InviteNotValidException.class);
    }

    @Test
    void databaseKeepsOnlyTheHashOfTheToken() {
        Setup s = setup();
        InviteService.IssuedInvite issued = issue(s);

        Object stored = inCompany(s.companyId, () -> entityManager
                .createNativeQuery("select token_hash from company_invite where id = :id")
                .setParameter("id", issued.invite().getId()).getSingleResult());
        assertThat(stored).isEqualTo(InviteToken.hash(issued.token())).isNotEqualTo(issued.token());
    }

    private InviteService.IssuedInvite issue(Setup s) {
        return inCompany(s.companyId, () -> inviteService.issueForAdmission(s.companyId, s.subjectId, s.email,
                "Beatriz", s.hrMembershipId));
    }

    private Setup setup() {
        UUID companyId = companyRepository.save(new Company(UUID.randomUUID(), "Arktall Teste Ltda",
                "Arktall Teste", UUID.randomUUID().toString().substring(0, 18), Instant.now())).getId();
        Person hr = person(UUID.randomUUID() + "@example.com");
        Membership hrMembership = inCompany(companyId, () -> membershipService.hireEmployee(hr.getId(), companyId,
                MembershipRole.HR, null, LocalDate.now(), ContractTerms.clt("RH", null, null), null));
        return new Setup(companyId, hrMembership.getId(), UUID.randomUUID(),
                "bea-" + UUID.randomUUID() + "@example.com");
    }

    private Person person(String email) {
        return personRepository.save(new Person(UUID.randomUUID(), email, "hash", Instant.now()));
    }

    private record Setup(UUID companyId, UUID hrMembershipId, UUID subjectId, String email) {
    }
}
