package com.arktall.membership.membership;

import com.arktall.membership.contract.ContractService;
import com.arktall.membership.contract.ContractTerms;
import com.arktall.membership.contract.EmploymentContract;
import com.arktall.membership.contract.EmploymentType;
import com.arktall.shared.authorization.CompanyContext;
import com.arktall.shared.authorization.RequireRole;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/companies/{companyId}/memberships")
public class MembershipController {

    private final MembershipService membershipService;
    private final MembershipQueryService membershipQueryService;
    private final ContractService contractService;

    public MembershipController(MembershipService membershipService,
                                 MembershipQueryService membershipQueryService,
                                 ContractService contractService) {
        this.membershipService = membershipService;
        this.membershipQueryService = membershipQueryService;
        this.contractService = contractService;
    }

    /** Pessoas da empresa (tela Pessoas): vínculos em aberto, ou também os encerrados com {@code includeEnded}. */
    @GetMapping
    public ResponseEntity<List<MemberResponse>> list(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @RequestParam(defaultValue = "false") boolean includeEnded) {
        List<MemberResponse> members = membershipQueryService.listMembers(context.companyId(), includeEnded)
                .stream()
                .map(summary -> new MemberResponse(toResponse(summary.membership()), summary.email()))
                .toList();
        return ResponseEntity.ok(members);
    }

    @PostMapping("/candidates")
    public ResponseEntity<MembershipResponse> registerCandidate(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @Valid @RequestBody RegisterCandidateRequest request) {
        Membership membership = membershipService.registerCandidate(request.personId(), context.companyId());
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(membership));
    }

    @PostMapping("/employees")
    public ResponseEntity<MembershipResponse> hireEmployee(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @Valid @RequestBody HireEmployeeRequest request) {
        Membership membership = membershipService.hireEmployee(request.personId(), context.companyId(),
                request.role(), request.departmentId(), request.startDate(), request.contract().toTerms(),
                context.membership().getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(membership));
    }

    @PostMapping("/{membershipId}/hire")
    public ResponseEntity<MembershipResponse> hireCandidate(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID membershipId,
            @Valid @RequestBody HireCandidateRequest request) {
        Membership membership = membershipService.hireCandidate(context.companyId(), membershipId, request.role(),
                request.departmentId(), request.startDate(), request.contract().toTerms(),
                context.membership().getId());
        return ResponseEntity.ok(toResponse(membership));
    }

    /** Troca de contrato no mesmo vínculo (DEC-RH-53): fecha a vigência atual na véspera e abre a nova. */
    @PostMapping("/{membershipId}/contracts")
    public ResponseEntity<ContractResponse> changeContract(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID membershipId,
            @Valid @RequestBody ChangeContractRequest request) {
        EmploymentContract contract = membershipService.changeContract(context.companyId(), membershipId,
                request.contract().toTerms(), request.effectiveDate(), context.membership().getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(ContractResponse.of(contract));
    }

    /** Histórico de contratos do vínculo (todas as vigências, da mais antiga à atual). */
    @GetMapping("/{membershipId}/contracts")
    public ResponseEntity<List<ContractResponse>> contracts(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID membershipId) {
        membershipService.findInCompany(context.companyId(), membershipId);
        return ResponseEntity.ok(contractService.history(membershipId).stream().map(ContractResponse::of).toList());
    }

    @PatchMapping("/{membershipId}/role")
    public ResponseEntity<MembershipResponse> changeRole(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID membershipId,
            @Valid @RequestBody ChangeRoleRequest request) {
        Membership membership = membershipService.changeRole(context.companyId(), membershipId, request.role());
        return ResponseEntity.ok(toResponse(membership));
    }

    @PatchMapping("/{membershipId}/transfer")
    public ResponseEntity<MembershipResponse> transfer(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID membershipId,
            @Valid @RequestBody TransferRequest request) {
        Membership membership = membershipService.transfer(context.companyId(), membershipId,
                request.departmentId(), request.jobTitle());
        return ResponseEntity.ok(toResponse(membership));
    }

    @PostMapping("/{membershipId}/terminate")
    public ResponseEntity<MembershipResponse> terminate(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID membershipId,
            @Valid @RequestBody TerminateRequest request) {
        Membership membership = membershipService.terminate(context.companyId(), membershipId, request.endDate(),
                request.endReason());
        return ResponseEntity.ok(toResponse(membership));
    }

    @PostMapping("/{membershipId}/managed-departments/{departmentId}")
    public ResponseEntity<Void> assignManager(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID membershipId,
            @PathVariable UUID departmentId) {
        membershipService.assignManager(context.companyId(), departmentId, membershipId);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PatchMapping("/{membershipId}/managed-departments/{departmentId}/unassign")
    public ResponseEntity<Void> unassignManager(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID membershipId,
            @PathVariable UUID departmentId) {
        membershipService.unassignManager(context.companyId(), departmentId, membershipId);
        return ResponseEntity.noContent().build();
    }

    private MembershipResponse toResponse(Membership membership) {
        return new MembershipResponse(membership.getId(), membership.getPersonId(), membership.getCompanyId(),
                membership.getType(), membership.getRole(), membership.getDepartmentId(), membership.getJobTitle(),
                membership.getStartDate(), membership.getEndDate());
    }

    public record RegisterCandidateRequest(@NotNull UUID personId) {
    }

    public record HireEmployeeRequest(@NotNull UUID personId, @NotNull MembershipRole role, UUID departmentId,
                                       @NotNull LocalDate startDate, @NotNull @Valid ContractTermsRequest contract) {
    }

    public record HireCandidateRequest(@NotNull MembershipRole role, UUID departmentId,
                                        @NotNull LocalDate startDate, @NotNull @Valid ContractTermsRequest contract) {
    }

    public record ChangeContractRequest(@NotNull LocalDate effectiveDate,
                                         @NotNull @Valid ContractTermsRequest contract) {
    }

    public record ContractTermsRequest(@NotNull EmploymentType employmentType, @Size(max = 150) String jobTitle,
                                        @PositiveOrZero BigDecimal salaryAmount, @Positive BigDecimal weeklyHours,
                                        @PositiveOrZero BigDecimal contractValue, LocalDate plannedEndDate) {
        public ContractTerms toTerms() {
            return new ContractTerms(employmentType, jobTitle, salaryAmount, weeklyHours, contractValue,
                    plannedEndDate);
        }
    }

    public record ContractResponse(UUID id, UUID membershipId, EmploymentType employmentType, String jobTitle,
                                    BigDecimal salaryAmount, BigDecimal weeklyHours, BigDecimal contractValue,
                                    LocalDate plannedEndDate, LocalDate validFrom, LocalDate validTo,
                                    EndReason endReason) {
        static ContractResponse of(EmploymentContract c) {
            return new ContractResponse(c.getId(), c.getMembershipId(), c.getEmploymentType(), c.getJobTitle(),
                    c.getSalaryAmount(), c.getWeeklyHours(), c.getContractValue(), c.getPlannedEndDate(),
                    c.getValidFrom(), c.getValidTo(), c.getEndReason());
        }
    }

    public record ChangeRoleRequest(@NotNull MembershipRole role) {
    }

    public record TransferRequest(UUID departmentId, String jobTitle) {
    }

    public record TerminateRequest(@NotNull LocalDate endDate, @NotNull EndReason endReason) {
    }

    public record MemberResponse(MembershipResponse membership, String email) {
    }

    public record MembershipResponse(UUID id, UUID personId, UUID companyId, MembershipType type,
                                      MembershipRole role, UUID departmentId, String jobTitle, LocalDate startDate,
                                      LocalDate endDate) {
    }
}
