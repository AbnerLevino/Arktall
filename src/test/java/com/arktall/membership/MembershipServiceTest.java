package com.arktall.membership;

import com.arktall.company.department.Department;
import com.arktall.company.department.DepartmentManager;
import com.arktall.company.department.DepartmentManagerRepository;
import com.arktall.company.department.DepartmentService;
import com.arktall.membership.assignment.MembershipAssignment;
import com.arktall.membership.assignment.MembershipAssignmentRepository;
import com.arktall.membership.contract.ContractService;
import com.arktall.membership.contract.ContractTerms;
import com.arktall.membership.contract.EmploymentContract;
import com.arktall.membership.exception.DepartmentManagerAlreadyAssignedException;
import com.arktall.membership.exception.ManagerRoleRequiredException;
import com.arktall.membership.exception.MembershipAlreadyOpenException;
import com.arktall.membership.exception.MembershipNotFoundException;
import com.arktall.shared.events.DomainEventPublisher;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MembershipServiceTest {

    private final MembershipRepository membershipRepository = mock(MembershipRepository.class);
    private final MembershipAssignmentRepository membershipAssignmentRepository =
            mock(MembershipAssignmentRepository.class);
    private final DepartmentManagerRepository departmentManagerRepository = mock(DepartmentManagerRepository.class);
    private final DepartmentService departmentService = mock(DepartmentService.class);
    private final ContractService contractService = mock(ContractService.class);
    private final MembershipService membershipService = new MembershipService(
            membershipRepository, membershipAssignmentRepository, departmentManagerRepository, departmentService,
            contractService, mock(com.arktall.shared.events.DomainEventPublisher.class));

    @org.junit.jupiter.api.BeforeEach
    void contractServiceOpensWhatItReceives() {
        when(contractService.open(any(), any(), any(), any(), any())).thenAnswer(invocation ->
                new com.arktall.membership.contract.EmploymentContract(UUID.randomUUID(), invocation.getArgument(0),
                        invocation.getArgument(1), invocation.getArgument(2), invocation.getArgument(3),
                        invocation.getArgument(4), Instant.now()));
    }

    @Test
    void hiresEmployeeAndOpensInitialAssignment() {
        UUID personId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        when(membershipRepository.findByPersonIdAndCompanyIdAndEndDateIsNull(personId, companyId))
                .thenReturn(Optional.empty());
        when(departmentService.findInCompany(companyId, departmentId))
                .thenReturn(new Department(departmentId, companyId, "Diretoria", null));
        when(membershipRepository.save(any(Membership.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Membership membership = membershipService.hireEmployee(personId, companyId, MembershipRole.ADMIN,
                departmentId, LocalDate.now(), ContractTerms.clt("CEO", null, null), null);

        assertThat(membership.getType()).isEqualTo(MembershipType.EMPLOYEE);
        assertThat(membership.isActive()).isTrue();
        assertThat(membership.getJobTitle()).isEqualTo("CEO");
        verify(membershipAssignmentRepository).save(any(MembershipAssignment.class));
        verify(contractService).open(any(), any(), any(), any(), any());
    }

    @Test
    void rejectsHiringWhenPersonAlreadyHasOpenMembership() {
        UUID personId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        Membership existing = new Membership(UUID.randomUUID(), personId, companyId, MembershipType.EMPLOYEE,
                MembershipRole.MEMBER, null, null, LocalDate.now(), Instant.now());
        when(membershipRepository.findByPersonIdAndCompanyIdAndEndDateIsNull(personId, companyId))
                .thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> membershipService.hireEmployee(personId, companyId, MembershipRole.MEMBER, null,
                LocalDate.now(), ContractTerms.clt(null, null, null), null))
                .isInstanceOf(MembershipAlreadyOpenException.class);

        verify(membershipRepository, never()).save(any());
    }

    @Test
    void hiringCandidateConvertsSameRowToEmployee() {
        UUID membershipId = UUID.randomUUID();
        UUID personId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        Membership candidate = new Membership(membershipId, personId, companyId, MembershipType.CANDIDATE,
                null, null, null, null, Instant.now());
        when(membershipRepository.findById(membershipId)).thenReturn(Optional.of(candidate));
        when(membershipRepository.save(any(Membership.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Membership hired = membershipService.hireCandidate(companyId, membershipId, MembershipRole.MEMBER, null,
                LocalDate.now(), ContractTerms.clt("Dev", null, null), null);

        assertThat(hired.getType()).isEqualTo(MembershipType.EMPLOYEE);
        assertThat(hired.getId()).isEqualTo(membershipId);
        verify(membershipAssignmentRepository).save(any(MembershipAssignment.class));
        verify(contractService).open(any(), any(), any(), any(), any());
    }

    @Test
    void rejectsOperationOnMembershipFromAnotherCompany() {
        UUID membershipId = UUID.randomUUID();
        Membership fromOtherCompany = new Membership(membershipId, UUID.randomUUID(), UUID.randomUUID(),
                MembershipType.EMPLOYEE, MembershipRole.MEMBER, null, null, LocalDate.now(), Instant.now());
        when(membershipRepository.findById(membershipId)).thenReturn(Optional.of(fromOtherCompany));

        assertThatThrownBy(() -> membershipService.changeRole(UUID.randomUUID(), membershipId, MembershipRole.HR))
                .isInstanceOf(MembershipNotFoundException.class);
    }

    @Test
    void demotingFromManagerClosesActiveDepartmentManagerAssignments() {
        UUID membershipId = UUID.randomUUID();
        Membership manager = new Membership(membershipId, UUID.randomUUID(), UUID.randomUUID(),
                MembershipType.EMPLOYEE, MembershipRole.MANAGER, null, null, LocalDate.now(), Instant.now());
        DepartmentManager active = new DepartmentManager(UUID.randomUUID(), UUID.randomUUID(), membershipId,
                manager.getCompanyId(), Instant.now());
        when(membershipRepository.findById(membershipId)).thenReturn(Optional.of(manager));
        when(membershipRepository.save(any(Membership.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(departmentManagerRepository.findByMembershipIdAndUnassignedAtIsNull(membershipId))
                .thenReturn(java.util.List.of(active));

        membershipService.changeRole(manager.getCompanyId(), membershipId, MembershipRole.MEMBER);

        assertThat(active.isActive()).isFalse();
        verify(departmentManagerRepository).save(active);
    }

    @Test
    void transferClosesOldAssignmentAndOpensNewOne() {
        UUID membershipId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID oldDepartmentId = UUID.randomUUID();
        UUID newDepartmentId = UUID.randomUUID();
        Membership membership = new Membership(membershipId, UUID.randomUUID(), companyId,
                MembershipType.EMPLOYEE, MembershipRole.MEMBER, oldDepartmentId, "Dev", LocalDate.now(),
                Instant.now());
        MembershipAssignment oldAssignment = new MembershipAssignment(UUID.randomUUID(), companyId,
                membershipId, "Dev", oldDepartmentId, Instant.now());
        when(membershipRepository.findById(membershipId)).thenReturn(Optional.of(membership));
        when(membershipRepository.save(any(Membership.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(membershipAssignmentRepository.findByMembershipIdAndUnassignedAtIsNull(membershipId))
                .thenReturn(Optional.of(oldAssignment));
        when(departmentService.findInCompany(companyId, newDepartmentId))
                .thenReturn(new Department(newDepartmentId, companyId, "Produto", null));

        Membership transferred = membershipService.transfer(companyId, membershipId, newDepartmentId, "Tech Lead");

        assertThat(oldAssignment.isActive()).isFalse();
        assertThat(transferred.getDepartmentId()).isEqualTo(newDepartmentId);
        assertThat(transferred.getJobTitle()).isEqualTo("Tech Lead");
        verify(membershipAssignmentRepository, times(2)).save(any(MembershipAssignment.class));
        // cargo mudou → nova vigência de contrato (DA-01)
        verify(contractService).findCurrent(membershipId);
    }

    @Test
    void terminateClosesAssignmentAndManagerRoles() {
        UUID membershipId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        Membership membership = new Membership(membershipId, UUID.randomUUID(), companyId,
                MembershipType.EMPLOYEE, MembershipRole.MANAGER, UUID.randomUUID(), "Lead", LocalDate.now(),
                Instant.now());
        MembershipAssignment assignment = new MembershipAssignment(UUID.randomUUID(), companyId,
                membershipId, "Lead", membership.getDepartmentId(), Instant.now());
        DepartmentManager departmentManager = new DepartmentManager(UUID.randomUUID(), UUID.randomUUID(),
                membershipId, companyId, Instant.now());
        when(membershipRepository.findById(membershipId)).thenReturn(Optional.of(membership));
        when(membershipRepository.save(any(Membership.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(membershipAssignmentRepository.findByMembershipIdAndUnassignedAtIsNull(membershipId))
                .thenReturn(Optional.of(assignment));
        when(departmentManagerRepository.findByMembershipIdAndUnassignedAtIsNull(membershipId))
                .thenReturn(java.util.List.of(departmentManager));

        Membership terminated = membershipService.terminate(companyId, membershipId, LocalDate.now(),
                EndReason.RESIGNATION);

        assertThat(terminated.isActive()).isFalse();
        verify(contractService).close(membershipId, LocalDate.now(), EndReason.RESIGNATION);
        assertThat(assignment.isActive()).isFalse();
        assertThat(departmentManager.isActive()).isFalse();
    }

    @Test
    void rejectsAssigningManagerWithoutManagerRole() {
        UUID membershipId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        Membership member = new Membership(membershipId, UUID.randomUUID(), companyId,
                MembershipType.EMPLOYEE, MembershipRole.MEMBER, null, null, LocalDate.now(), Instant.now());
        when(membershipRepository.findById(membershipId)).thenReturn(Optional.of(member));

        assertThatThrownBy(() -> membershipService.assignManager(companyId, UUID.randomUUID(), membershipId))
                .isInstanceOf(ManagerRoleRequiredException.class);
    }

    @Test
    void rejectsDuplicateActiveManagerAssignment() {
        UUID membershipId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        Membership manager = new Membership(membershipId, UUID.randomUUID(), companyId,
                MembershipType.EMPLOYEE, MembershipRole.MANAGER, null, null, LocalDate.now(), Instant.now());
        DepartmentManager existing = new DepartmentManager(UUID.randomUUID(), departmentId, membershipId,
                companyId, Instant.now());
        when(membershipRepository.findById(membershipId)).thenReturn(Optional.of(manager));
        when(departmentService.findInCompany(companyId, departmentId))
                .thenReturn(new Department(departmentId, companyId, "Produto", null));
        when(departmentManagerRepository.findByDepartmentIdAndMembershipIdAndUnassignedAtIsNull(departmentId,
                membershipId)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> membershipService.assignManager(companyId, departmentId, membershipId))
                .isInstanceOf(DepartmentManagerAlreadyAssignedException.class);
    }

    /**
     * Passo 0.6: toda operação que grava em mais de uma tabela (vínculo + histórico + gerências + outbox) precisa
     * de transação própria — se a segunda gravação falhar, a primeira é desfeita. Este teste trava a regressão:
     * qualquer método público de escrita novo ou existente sem {@code @Transactional} falha aqui.
     */
    @Test
    void everyWritingOperationIsTransactional() {
        java.util.Set<String> writing = java.util.Set.of("registerCandidate", "hireEmployee", "hireCandidate",
                "changeRole", "transfer", "terminate", "assignManager", "unassignManager", "changeContract",
                "closeCandidacy");
        java.util.List<String> missing = java.util.Arrays.stream(MembershipService.class.getDeclaredMethods())
                .filter(method -> writing.contains(method.getName()))
                .filter(method -> !method.isAnnotationPresent(
                        org.springframework.transaction.annotation.Transactional.class))
                .map(java.lang.reflect.Method::getName)
                .toList();
        assertThat(missing).isEmpty();
    }
}
