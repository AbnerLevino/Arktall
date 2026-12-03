package com.arktall.membership;

import com.arktall.company.department.DepartmentManager;
import com.arktall.company.department.DepartmentManagerRepository;
import com.arktall.company.department.DepartmentService;
import com.arktall.membership.assignment.MembershipAssignment;
import com.arktall.membership.assignment.MembershipAssignmentRepository;
import com.arktall.membership.contract.ContractService;
import com.arktall.membership.contract.ContractTerms;
import com.arktall.membership.contract.EmploymentContract;
import com.arktall.membership.exception.DepartmentManagerAlreadyAssignedException;
import com.arktall.membership.exception.DepartmentManagerAssignmentNotFoundException;
import com.arktall.membership.exception.InactiveMembershipException;
import com.arktall.membership.exception.ManagerRoleRequiredException;
import com.arktall.membership.exception.MembershipAlreadyOpenException;
import com.arktall.membership.exception.MembershipNotFoundException;
import com.arktall.membership.exception.MembershipTypeException;
import com.arktall.shared.events.DomainEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class MembershipService {

    private final MembershipRepository membershipRepository;
    private final MembershipAssignmentRepository membershipAssignmentRepository;
    private final DepartmentManagerRepository departmentManagerRepository;
    private final DepartmentService departmentService;
    private final ContractService contractService;
    private final DomainEventPublisher events;

    public MembershipService(MembershipRepository membershipRepository,
                              MembershipAssignmentRepository membershipAssignmentRepository,
                              DepartmentManagerRepository departmentManagerRepository,
                              DepartmentService departmentService,
                              ContractService contractService,
                              DomainEventPublisher events) {
        this.membershipRepository = membershipRepository;
        this.membershipAssignmentRepository = membershipAssignmentRepository;
        this.departmentManagerRepository = departmentManagerRepository;
        this.departmentService = departmentService;
        this.contractService = contractService;
        this.events = events;
    }

    @Transactional
    public Membership registerCandidate(UUID personId, UUID companyId) {
        requireNoOpenMembership(personId, companyId);
        Instant now = Instant.now();
        Membership membership = new Membership(UUID.randomUUID(), personId, companyId, MembershipType.CANDIDATE,
                null, null, null, null, now);
        return membershipRepository.save(membership);
    }

    /** Contrata direto (sem candidatura): abre o vínculo, a lotação e a primeira vigência do contrato. */
    @Transactional
    public Membership hireEmployee(UUID personId, UUID companyId, MembershipRole role, UUID departmentId,
                                    LocalDate startDate, ContractTerms terms, UUID actorMembershipId) {
        requireNoOpenMembership(personId, companyId);
        requireDepartmentInCompany(companyId, departmentId);
        Instant now = Instant.now();
        Membership membership = new Membership(UUID.randomUUID(), personId, companyId, MembershipType.EMPLOYEE,
                role, departmentId, terms.jobTitle(), startDate, now);
        membership = membershipRepository.save(membership);
        openAssignment(membership, departmentId, terms.jobTitle(), now);
        EmploymentContract contract = contractService.open(companyId, membership.getId(), terms, startDate,
                actorMembershipId);
        publishHired(membership, contract);
        return membership;
    }

    /** Converte o vínculo de candidato em colaborador (fim da admissão) e abre a primeira vigência do contrato. */
    @Transactional
    public Membership hireCandidate(UUID companyId, UUID membershipId, MembershipRole role, UUID departmentId,
                                     LocalDate startDate, ContractTerms terms, UUID actorMembershipId) {
        Membership membership = activeMembershipFor(companyId, membershipId);
        if (membership.isEmployee()) {
            throw new MembershipTypeException(membershipId, "membership is already an employee membership");
        }
        requireDepartmentInCompany(companyId, departmentId);
        Instant now = Instant.now();
        membership.hire(role, departmentId, terms.jobTitle(), startDate, now);
        membership = membershipRepository.save(membership);
        openAssignment(membership, departmentId, terms.jobTitle(), now);
        EmploymentContract contract = contractService.open(companyId, membership.getId(), terms, startDate,
                actorMembershipId);
        publishHired(membership, contract);
        return membership;
    }

    /**
     * Troca de contrato no mesmo vínculo (DEC-RH-53, RA-14): experiência → indeterminado, estágio → CLT, promoção.
     * Se o cargo muda, o espelho no vínculo e a lotação acompanham.
     */
    @Transactional
    public EmploymentContract changeContract(UUID companyId, UUID membershipId, ContractTerms terms,
                                             LocalDate effectiveDate, UUID actorMembershipId) {
        Membership membership = activeEmployeeFor(companyId, membershipId);
        EmploymentContract contract = contractService.change(companyId, membershipId, terms, effectiveDate,
                actorMembershipId);
        if (!Objects.equals(membership.getJobTitle(), terms.jobTitle())) {
            Instant now = Instant.now();
            closeActiveAssignment(membershipId, now);
            membership.mirrorJobTitle(terms.jobTitle(), now);
            membershipRepository.save(membership);
            openAssignment(membership, membership.getDepartmentId(), terms.jobTitle(), now);
        }
        publish(membership, MembershipEvents.CONTRACT_CHANGED, payload(membership,
                "contractId", contract.getId(), "employmentType", contract.getEmploymentType(),
                "effectiveDate", contract.getValidFrom(), "plannedEndDate", contract.getPlannedEndDate()));
        return contract;
    }

    @Transactional
    public Membership changeRole(UUID companyId, UUID membershipId, MembershipRole newRole) {
        Membership membership = activeEmployeeFor(companyId, membershipId);
        Instant now = Instant.now();
        boolean wasManager = membership.getRole() == MembershipRole.MANAGER;
        membership.changeRole(newRole, now);
        membership = membershipRepository.save(membership);
        if (wasManager && newRole != MembershipRole.MANAGER) {
            closeActiveManagerAssignments(membershipId, now);
        }
        publish(membership, MembershipEvents.ROLE_CHANGED, payload(membership, "role", newRole));
        return membership;
    }

    /**
     * Realocação de departamento. Cargo é condição do contrato (DA-01): se {@code newJobTitle} for diferente do
     * cargo atual, abre uma nova vigência de contrato a partir de hoje com os mesmos termos e o cargo novo.
     */
    @Transactional
    public Membership transfer(UUID companyId, UUID membershipId, UUID newDepartmentId, String newJobTitle) {
        Membership membership = activeEmployeeFor(companyId, membershipId);
        requireDepartmentInCompany(companyId, newDepartmentId);
        Instant now = Instant.now();
        String jobTitle = newJobTitle == null ? membership.getJobTitle() : newJobTitle;
        if (!Objects.equals(jobTitle, membership.getJobTitle())) {
            contractService.findCurrent(membershipId).ifPresent(current -> contractService.change(companyId,
                    membershipId, current.terms().withJobTitle(jobTitle), LocalDate.now(), null));
        }
        closeActiveAssignment(membershipId, now);
        membership.assignTo(newDepartmentId, jobTitle, now);
        membership = membershipRepository.save(membership);
        openAssignment(membership, newDepartmentId, jobTitle, now);
        publish(membership, MembershipEvents.PERSON_TRANSFERRED, payload(membership,
                "departmentId", newDepartmentId, "jobTitle", jobTitle));
        return membership;
    }

    @Transactional
    public Membership terminate(UUID companyId, UUID membershipId, LocalDate endDate, EndReason endReason) {
        Membership membership = activeEmployeeFor(companyId, membershipId);
        Instant now = Instant.now();
        contractService.close(membershipId, endDate, endReason);
        membership.terminate(endDate, now);
        membership = membershipRepository.save(membership);
        closeActiveAssignment(membershipId, now);
        closeActiveManagerAssignments(membershipId, now);
        publish(membership, MembershipEvents.PERSON_TERMINATED, payload(membership, "endDate", endDate,
                "endReason", endReason));
        return membership;
    }

    @Transactional
    public DepartmentManager assignManager(UUID companyId, UUID departmentId, UUID membershipId) {
        Membership membership = activeEmployeeFor(companyId, membershipId);
        if (membership.getRole() != MembershipRole.MANAGER) {
            throw new ManagerRoleRequiredException(membershipId);
        }
        departmentService.findInCompany(companyId, departmentId);
        departmentManagerRepository.findByDepartmentIdAndMembershipIdAndUnassignedAtIsNull(departmentId, membershipId)
                .ifPresent(existing -> {
                    throw new DepartmentManagerAlreadyAssignedException(departmentId, membershipId);
                });
        DepartmentManager departmentManager = new DepartmentManager(UUID.randomUUID(), departmentId, membershipId,
                companyId, Instant.now());
        return departmentManagerRepository.save(departmentManager);
    }

    @Transactional
    public void unassignManager(UUID companyId, UUID departmentId, UUID membershipId) {
        DepartmentManager departmentManager = departmentManagerRepository
                .findByDepartmentIdAndMembershipIdAndUnassignedAtIsNull(departmentId, membershipId)
                .filter(dm -> dm.getCompanyId().equals(companyId))
                .orElseThrow(() -> new DepartmentManagerAssignmentNotFoundException(departmentId, membershipId));
        departmentManager.close(Instant.now());
        departmentManagerRepository.save(departmentManager);
    }

    /**
     * Encerra um vínculo de candidato sem contratar (ex.: admissão cancelada, DEC-RH-69). Não apaga: grava a data de
     * fim; o motivo fica com quem pediu o encerramento (a admissão guarda o seu).
     */
    @Transactional
    public Membership closeCandidacy(UUID companyId, UUID membershipId, LocalDate endDate) {
        Membership membership = activeMembershipFor(companyId, membershipId);
        if (membership.isEmployee()) {
            throw new MembershipTypeException(membershipId, "candidate membership expected");
        }
        membership.terminate(endDate, Instant.now());
        membership = membershipRepository.save(membership);
        publish(membership, MembershipEvents.CANDIDACY_CLOSED, payload(membership, "endDate", endDate));
        return membership;
    }

    public Membership findById(UUID membershipId) {
        return membershipRepository.findById(membershipId)
                .orElseThrow(() -> new MembershipNotFoundException(membershipId));
    }

    /**
     * Mesma busca de {@link #findById}, mas também confirma que o vínculo é da empresa informada — evita que
     * alguém autorizado numa empresa manipule um vínculo de outra só por adivinhar/saber o UUID.
     */
    public Membership findInCompany(UUID companyId, UUID membershipId) {
        Membership membership = findById(membershipId);
        if (!membership.getCompanyId().equals(companyId)) {
            throw new MembershipNotFoundException(membershipId);
        }
        return membership;
    }

    private Membership activeMembershipFor(UUID companyId, UUID membershipId) {
        Membership membership = findInCompany(companyId, membershipId);
        if (!membership.isActive()) {
            throw new InactiveMembershipException(membershipId);
        }
        return membership;
    }

    private Membership activeEmployeeFor(UUID companyId, UUID membershipId) {
        Membership membership = activeMembershipFor(companyId, membershipId);
        if (!membership.isEmployee()) {
            throw new MembershipTypeException(membershipId, "employee membership expected");
        }
        return membership;
    }

    private void requireNoOpenMembership(UUID personId, UUID companyId) {
        membershipRepository.findByPersonIdAndCompanyIdAndEndDateIsNull(personId, companyId)
                .ifPresent(existing -> {
                    throw new MembershipAlreadyOpenException(personId, companyId);
                });
    }

    private void requireDepartmentInCompany(UUID companyId, UUID departmentId) {
        if (departmentId != null) {
            departmentService.findInCompany(companyId, departmentId);
        }
    }

    private void openAssignment(Membership membership, UUID departmentId, String jobTitle, Instant now) {
        MembershipAssignment assignment = new MembershipAssignment(UUID.randomUUID(), membership.getCompanyId(),
                membership.getId(), jobTitle, departmentId, now);
        membershipAssignmentRepository.save(assignment);
    }

    private void closeActiveAssignment(UUID membershipId, Instant now) {
        membershipAssignmentRepository.findByMembershipIdAndUnassignedAtIsNull(membershipId)
                .ifPresent(assignment -> {
                    assignment.close(now);
                    membershipAssignmentRepository.save(assignment);
                });
    }

    private void closeActiveManagerAssignments(UUID membershipId, Instant now) {
        departmentManagerRepository.findByMembershipIdAndUnassignedAtIsNull(membershipId)
                .forEach(departmentManager -> {
                    departmentManager.close(now);
                    departmentManagerRepository.save(departmentManager);
                });
    }

    private void publishHired(Membership membership, EmploymentContract contract) {
        LocalDate start = membership.getStartDate();
        publish(membership, MembershipEvents.PERSON_HIRED, payload(membership,
                "role", membership.getRole(), "departmentId", membership.getDepartmentId(),
                "jobTitle", membership.getJobTitle(), "startDate", start,
                // Acessos: tarefas de acesso nascem com prazo = um dia antes do início (ADMISSAO-TECNICO §4.1)
                "accessDueDate", start.minusDays(1),
                "contractId", contract.getId(), "employmentType", contract.getEmploymentType(),
                "plannedEndDate", contract.getPlannedEndDate()));
    }

    private void publish(Membership membership, String eventType, Map<String, Object> payload) {
        events.publish(membership.getCompanyId(), eventType, MembershipEvents.AGGREGATE, membership.getId(),
                payload);
    }

    /** Payload só com ids, datas e códigos (texto), sem dado pessoal; valores nulos ficam de fora. */
    private static Map<String, Object> payload(Membership membership, Object... keyValues) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("membershipId", membership.getId().toString());
        payload.put("personId", membership.getPersonId().toString());
        for (int i = 0; i < keyValues.length; i += 2) {
            if (keyValues[i + 1] != null) {
                payload.put((String) keyValues[i], keyValues[i + 1].toString());
            }
        }
        return payload;
    }
}
