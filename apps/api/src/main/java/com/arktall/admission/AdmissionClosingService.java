package com.arktall.admission;

import com.arktall.admission.exception.AdmissionRuleException;
import com.arktall.core.audit.AuditAction;
import com.arktall.core.audit.AuditService;
import com.arktall.core.document.DocumentService;
import com.arktall.membership.Membership;
import com.arktall.membership.MembershipService;
import com.arktall.membership.contract.ContractService;
import com.arktall.membership.contract.EmploymentContract;
import com.arktall.membership.invite.InviteService;
import com.arktall.shared.authorization.CompanyContext;
import com.arktall.shared.events.DomainEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Fim da admissão (A8): concluir, cancelar e reabrir após o contador. A conclusão é UMA transação: o vínculo vira
 * colaborador ({@code hireCandidate}), o {@code employment_contract} nasce com os termos da admissão, os eventos vão
 * para a outbox e a retenção é recalculada — ou acontece tudo, ou nada (ADMISSAO-TECNICO §4.1 passo 8).
 */
@Service
public class AdmissionClosingService {

    private final AdmissionAccess access;
    private final AdmissionService admissionService;
    private final AdmissionRepository admissionRepository;
    private final MembershipService membershipService;
    private final ContractService contractService;
    private final InviteService inviteService;
    private final DocumentService documentService;
    private final AuditService auditService;
    private final DomainEventPublisher events;

    private final AdmissionStepService steps;

    public AdmissionClosingService(AdmissionAccess access, AdmissionService admissionService,
                                   AdmissionRepository admissionRepository, MembershipService membershipService,
                                   ContractService contractService, InviteService inviteService,
                                   DocumentService documentService, AuditService auditService,
                                   DomainEventPublisher events, AdmissionStepService steps) {
        this.access = access;
        this.admissionService = admissionService;
        this.admissionRepository = admissionRepository;
        this.membershipService = membershipService;
        this.contractService = contractService;
        this.inviteService = inviteService;
        this.documentService = documentService;
        this.auditService = auditService;
        this.steps = steps;
        this.events = events;
    }

    /** Conclui: só com todos os itens obrigatórios aprovados ou dispensados (RA-11 revisada). */
    @Transactional
    public Admission conclude(CompanyContext hr, UUID admissionId) {
        Admission admission = access.forHr(hr, admissionId);
        AdmissionStateMachine.next(admission.getStatus(), AdmissionAction.CONCLUDE);
        requireAllRequiredResolved(admission);
        steps.requireRegistrationIfApplies(admission);
        if (admission.getMembershipId() == null) {
            throw new AdmissionRuleException("O admitido ainda não aceitou o convite.");
        }
        Membership hired = membershipService.hireCandidate(hr.companyId(), admission.getMembershipId(),
                admission.getRole(), admission.getDepartmentId(), admission.getStartDate(), admission.terms(),
                hr.membership().getId());
        EmploymentContract contract = contractService.findCurrent(hired.getId()).orElseThrow();
        Instant now = Instant.now();
        admission.conclude(hr.membership().getId(), contract.getId(), now);
        admissionRepository.save(admission);
        documentService.recalculateActive(hired.getId());

        Map<String, Object> payload = AdmissionService.payload(admission);
        payload.put("contractId", contract.getId().toString());
        if (admission.getManagerMembershipId() != null) {
            payload.put("managerMembershipId", admission.getManagerMembershipId().toString());
        }
        events.publish(hr.companyId(), AdmissionEvents.CONCLUDED, AdmissionEvents.AGGREGATE, admission.getId(),
                payload);
        auditService.record(hr.companyId(), AdmissionService.actor(hr), AuditAction.CONCLUDE,
                AdmissionService.ENTITY, admission.getId(), Map.of("contractId", contract.getId()));
        return admission;
    }

    /**
     * Cancela com motivo. Se já houver vínculo CANDIDATE, ele é encerrado (não apagado) — o evento CandidacyClosed
     * leva os documentos à retenção de fim da finalidade (LGPD arts. 15 e 16). Convites em aberto são revogados.
     */
    @Transactional
    public Admission cancel(CompanyContext hr, UUID admissionId, String reason) {
        AdmissionService.requireText(reason, "Informe o motivo do cancelamento.");
        Admission admission = access.forHr(hr, admissionId);
        Instant now = Instant.now();
        admission.cancel(hr.membership().getId(), reason.strip(), now);
        admissionRepository.save(admission);
        if (admission.getMembershipId() != null) {
            Membership membership = membershipService.findInCompany(hr.companyId(), admission.getMembershipId());
            if (membership.isActive() && !membership.isEmployee()) {
                membershipService.closeCandidacy(hr.companyId(), membership.getId(), LocalDate.now());
            }
        }
        inviteService.revokeOpenForSubject(hr.companyId(), admission.getId(), hr.membership().getId());
        events.publish(hr.companyId(), AdmissionEvents.CANCELLED, AdmissionEvents.AGGREGATE, admission.getId(),
                AdmissionService.payload(admission));
        auditService.record(hr.companyId(), AdmissionService.actor(hr), AuditAction.CANCEL, AdmissionService.ENTITY,
                admission.getId(), Map.of("reason", reason.strip()));
        return admission;
    }

    /** O contador apontou problema: volta para a revisão do RH. */
    @Transactional
    public Admission reopen(CompanyContext hr, UUID admissionId, String reason) {
        Admission admission = access.forHr(hr, admissionId);
        admission.apply(AdmissionAction.REOPEN, Instant.now());
        admissionRepository.save(admission);
        steps.cancelRegistration(admission);
        auditService.record(hr.companyId(), AdmissionService.actor(hr), AuditAction.REOPEN, AdmissionService.ENTITY,
                admission.getId(), reason == null || reason.isBlank() ? Map.of() : Map.of("reason", reason.strip()));
        return admission;
    }

    void requireAllRequiredResolved(Admission admission) {
        List<String> pending = admissionService.details(admission).items().stream()
                .filter(v -> v.item().isRequired() && !v.item().getStatus().isResolved())
                .map(v -> v.requirement().getLabel())
                .toList();
        if (!pending.isEmpty()) {
            throw new AdmissionRuleException("Itens obrigatórios ainda não aprovados nem dispensados: "
                    + String.join(", ", pending) + ".");
        }
    }
}
