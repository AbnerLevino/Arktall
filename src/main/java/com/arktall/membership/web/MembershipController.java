package com.arktall.membership.web;

import com.arktall.membership.Membership;
import com.arktall.membership.MembershipQueryService;
import com.arktall.membership.MembershipRole;
import com.arktall.membership.MembershipService;
import com.arktall.membership.contract.ContractService;
import com.arktall.membership.contract.EmploymentContract;
import com.arktall.membership.web.dto.ChangeContractRequest;
import com.arktall.membership.web.dto.ChangeRoleRequest;
import com.arktall.membership.web.dto.ContractResponse;
import com.arktall.membership.web.dto.HireCandidateRequest;
import com.arktall.membership.web.dto.HireEmployeeRequest;
import com.arktall.membership.web.dto.MemberResponse;
import com.arktall.membership.web.dto.MembershipResponse;
import com.arktall.membership.web.dto.RegisterCandidateRequest;
import com.arktall.membership.web.dto.TerminateRequest;
import com.arktall.membership.web.dto.TransferRequest;
import com.arktall.shared.authorization.CompanyContext;
import com.arktall.shared.authorization.RequireRole;
import jakarta.validation.Valid;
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
}
