package com.arktall.membership.invite;

import com.arktall.company.Company;
import com.arktall.company.CompanyService;
import com.arktall.identity.person.Person;
import com.arktall.identity.person.PersonDirectory;
import com.arktall.membership.Membership;
import com.arktall.membership.MembershipRepository;
import com.arktall.membership.MembershipService;
import com.arktall.membership.invite.exception.AlreadyInTeamException;
import com.arktall.membership.invite.exception.InviteEmailMismatchException;
import com.arktall.membership.invite.exception.InviteNotValidException;
import com.arktall.shared.authorization.CompanyRlsContext;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Convites por link (DEC-RH-67). Criar e revogar rodam dentro de uma rota de empresa (RLS já aplicado). Pré-visualizar
 * e aceitar rodam fora dela: a empresa vem do próprio token e o serviço aplica o RLS dela antes de ler o convite.
 */
@Service
public class InviteService {

    /** Validade do convite de admissão: tempo para a pessoa abrir o link com calma; o RH gera outro se precisar. */
    static final Duration ADMISSION_VALIDITY = Duration.ofDays(14);

    private final CompanyInviteRepository repository;
    private final CompanyService companyService;
    private final PersonDirectory personDirectory;
    private final MembershipRepository membershipRepository;
    private final MembershipService membershipService;
    private final CompanyRlsContext companyRlsContext;
    private final ObjectProvider<InviteAcceptedHandler> handlers;
    private final String appBaseUrl;

    public InviteService(CompanyInviteRepository repository, CompanyService companyService,
                         PersonDirectory personDirectory, MembershipRepository membershipRepository,
                         MembershipService membershipService, CompanyRlsContext companyRlsContext,
                         ObjectProvider<InviteAcceptedHandler> handlers,
                         @Value("${arktall.app.base-url}") String appBaseUrl) {
        this.repository = repository;
        this.companyService = companyService;
        this.personDirectory = personDirectory;
        this.membershipRepository = membershipRepository;
        this.membershipService = membershipService;
        this.companyRlsContext = companyRlsContext;
        this.handlers = handlers;
        this.appBaseUrl = appBaseUrl;
    }

    /**
     * Cria o convite de uma admissão, revogando o anterior em aberto para o mesmo e-mail (um link válido por vez).
     * Devolve o token em claro uma única vez — o banco só guarda o hash.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public IssuedInvite issueForAdmission(UUID companyId, UUID admissionId, String email, String name,
                                          UUID actorMembershipId) {
        Instant now = Instant.now();
        repository.findByCompanyIdAndPurposeAndUsedAtIsNullAndRevokedAtIsNull(companyId, InvitePurpose.ADMISSION)
                .stream()
                .filter(open -> open.getInviteeEmail().equalsIgnoreCase(email)
                        || admissionId.equals(open.getSubjectId()))
                .forEach(open -> {
                    open.revoke(actorMembershipId, now);
                    repository.saveAndFlush(open);
                });
        String token = InviteToken.generate(companyId);
        CompanyInvite invite = repository.save(new CompanyInvite(UUID.randomUUID(), companyId,
                InviteToken.hash(token), InvitePurpose.ADMISSION, admissionId, email.strip(), name, actorMembershipId,
                now, now.plus(ADMISSION_VALIDITY)));
        return new IssuedInvite(invite, token, appBaseUrl + "/convite/" + token);
    }

    /** Revoga os convites em aberto de uma admissão (ex.: admissão cancelada). */
    @Transactional(propagation = Propagation.MANDATORY)
    public void revokeOpenForSubject(UUID companyId, UUID subjectId, UUID actorMembershipId) {
        Instant now = Instant.now();
        repository.findByCompanyIdAndPurposeAndSubjectIdOrderByCreatedAtDesc(companyId, InvitePurpose.ADMISSION,
                        subjectId).stream()
                .filter(CompanyInvite::isOpen)
                .forEach(invite -> {
                    invite.revoke(actorMembershipId, now);
                    repository.save(invite);
                });
    }

    @Transactional(readOnly = true)
    public List<CompanyInvite> forSubject(UUID companyId, UUID subjectId) {
        return repository.findByCompanyIdAndPurposeAndSubjectIdOrderByCreatedAtDesc(companyId,
                InvitePurpose.ADMISSION, subjectId);
    }

    /** O que a tela de boas-vindas mostra antes do login: empresa e para quem é. Só convites válidos. */
    @Transactional(readOnly = true)
    public InvitePreview preview(String token) {
        CompanyInvite invite = findValid(token);
        Company company = companyService.findById(invite.getCompanyId());
        return new InvitePreview(company.getTradeName() != null ? company.getTradeName() : company.getLegalName(),
                invite.getInviteeName(), maskEmail(invite.getInviteeEmail()), invite.getPurpose(),
                invite.getExpiresAt());
    }

    /**
     * Aceite pela pessoa logada: o e-mail da conta tem de ser o do convite. Na finalidade ADMISSION, cria (ou
     * reaproveita) o vínculo CANDIDATE e chama o módulo dono da finalidade, tudo na mesma transação.
     */
    @Transactional
    public AcceptedInvite accept(String token, UUID personId) {
        CompanyInvite invite = findValid(token);
        Person person = personDirectory.find(personId).orElseThrow(InviteNotValidException::new);
        if (!person.getEmail().equalsIgnoreCase(invite.getInviteeEmail())) {
            throw new InviteEmailMismatchException();
        }
        if (invite.getPurpose() != InvitePurpose.ADMISSION) {
            throw new InviteNotValidException();
        }
        Membership membership = membershipRepository
                .findByPersonIdAndCompanyIdAndEndDateIsNull(personId, invite.getCompanyId())
                .map(open -> {
                    if (open.isEmployee()) {
                        throw new AlreadyInTeamException();
                    }
                    return open;
                })
                .orElseGet(() -> membershipService.registerCandidate(personId, invite.getCompanyId()));
        invite.markUsed(membership.getId(), Instant.now());
        repository.save(invite);
        handlers.orderedStream()
                .filter(handler -> handler.purpose() == invite.getPurpose())
                .forEach(handler -> handler.onAccepted(invite, membership));
        return new AcceptedInvite(invite.getCompanyId(), membership.getId(), invite.getPurpose(),
                invite.getSubjectId());
    }

    private CompanyInvite findValid(String token) {
        UUID companyId = InviteToken.companyOf(token).orElseThrow(InviteNotValidException::new);
        companyRlsContext.apply(companyId);
        CompanyInvite invite = repository.findByTokenHash(InviteToken.hash(token))
                .filter(found -> found.getCompanyId().equals(companyId))
                .orElseThrow(InviteNotValidException::new);
        if (invite.stateAt(Instant.now()) != CompanyInvite.InviteState.VALID
                || !companyService.findById(companyId).isActive()) {
            throw new InviteNotValidException();
        }
        return invite;
    }

    static String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) {
            return "***" + email.substring(Math.max(at, 0));
        }
        return email.charAt(0) + "***" + email.substring(at);
    }

    public record IssuedInvite(CompanyInvite invite, String token, String link) {
    }

    public record InvitePreview(String companyName, String inviteeName, String maskedEmail, InvitePurpose purpose,
                                Instant expiresAt) {
    }

    public record AcceptedInvite(UUID companyId, UUID membershipId, InvitePurpose purpose, UUID subjectId) {
    }
}
