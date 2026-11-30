package com.arktall.membership.membership;

import com.arktall.company.department.DepartmentManager;
import com.arktall.company.department.DepartmentManagerRepository;
import com.arktall.company.department.DepartmentService;
import com.arktall.membership.assignment.MembershipAssignment;
import com.arktall.membership.assignment.MembershipAssignmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Service
public class MembershipService {

    private final MembershipRepository membershipRepository;
    private final MembershipAssignmentRepository membershipAssignmentRepository;
    private final DepartmentManagerRepository departmentManagerRepository;
    private final DepartmentService departmentService;

    public MembershipService(MembershipRepository membershipRepository,
                              MembershipAssignmentRepository membershipAssignmentRepository,
                              DepartmentManagerRepository departmentManagerRepository,
                              DepartmentService departmentService) {
        this.membershipRepository = membershipRepository;
        this.membershipAssignmentRepository = membershipAssignmentRepository;
        this.departmentManagerRepository = departmentManagerRepository;
        this.departmentService = departmentService;
    }

    @Transactional
    public Membership registerCandidate(UUID personId, UUID companyId) {
        requireNoOpenMembership(personId, companyId);
        Instant now = Instant.now();
        Membership membership = new Membership(UUID.randomUUID(), personId, companyId, MembershipType.CANDIDATE,
                null, null, null, null, now);
        return membershipRepository.save(membership);
    }

    @Transactional
    public Membership hireEmployee(UUID personId, UUID companyId, MembershipRole role, UUID departmentId,
                                    String jobTitle, LocalDate startDate) {
        requireNoOpenMembership(personId, companyId);
        requireDepartmentInCompany(companyId, departmentId);
        Instant now = Instant.now();
        Membership membership = new Membership(UUID.randomUUID(), personId, companyId, MembershipType.EMPLOYEE,
                role, departmentId, jobTitle, startDate, now);
        membership = membershipRepository.save(membership);
        openAssignment(membership, departmentId, jobTitle, now);
        return membership;
    }

    @Transactional
    public Membership hireCandidate(UUID companyId, UUID membershipId, MembershipRole role, UUID departmentId,
                                     String jobTitle, LocalDate startDate) {
        Membership membership = activeMembershipFor(companyId, membershipId);
        if (membership.isEmployee()) {
            throw new MembershipTypeException(membershipId, "membership is already an employee membership");
        }
        requireDepartmentInCompany(companyId, departmentId);
        Instant now = Instant.now();
        membership.hire(role, departmentId, jobTitle, startDate, now);
        membership = membershipRepository.save(membership);
        openAssignment(membership, departmentId, jobTitle, now);
        return membership;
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
        return membership;
    }

    @Transactional
    public Membership transfer(UUID companyId, UUID membershipId, UUID newDepartmentId, String newJobTitle) {
        Membership membership = activeEmployeeFor(companyId, membershipId);
        requireDepartmentInCompany(companyId, newDepartmentId);
        Instant now = Instant.now();
        closeActiveAssignment(membershipId, now);
        membership.assignTo(newDepartmentId, newJobTitle, now);
        membership = membershipRepository.save(membership);
        openAssignment(membership, newDepartmentId, newJobTitle, now);
        return membership;
    }

    @Transactional
    public Membership terminate(UUID companyId, UUID membershipId, LocalDate endDate, EndReason endReason) {
        Membership membership = activeEmployeeFor(companyId, membershipId);
        Instant now = Instant.now();
        membership.terminate(endDate, endReason, now);
        membership = membershipRepository.save(membership);
        closeActiveAssignment(membershipId, now);
        closeActiveManagerAssignments(membershipId, now);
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
}
