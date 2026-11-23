package com.arktall.rh.company.company;

import com.arktall.rh.shared.authorization.CompanyContext;
import com.arktall.rh.shared.authorization.PlatformAdminContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/companies")
public class CompanyController {

    private final CompanyService companyService;

    public CompanyController(CompanyService companyService) {
        this.companyService = companyService;
    }

    @PostMapping
    public ResponseEntity<CompanyResponse> create(PlatformAdminContext admin,
                                                    @Valid @RequestBody CreateCompanyRequest request) {
        Company company = companyService.create(request.legalName(), request.tradeName(), request.taxId(),
                admin.platformAdminId());
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(company));
    }

    /** Busca do Painel Arktall por nome ou CNPJ ({@code ?q=}), sem lista geral (DEC-RH-43). Só {@code platform_admin}. */
    @GetMapping
    public ResponseEntity<List<CompanyResponse>> search(PlatformAdminContext admin, @RequestParam String q) {
        return ResponseEntity.ok(companyService.search(q).stream().map(this::toResponse).toList());
    }

    @PatchMapping("/{companyId}/status")
    public ResponseEntity<CompanyResponse> changeStatus(PlatformAdminContext admin,
                                                          @PathVariable UUID companyId,
                                                          @Valid @RequestBody ChangeCompanyStatusRequest request) {
        Company company = companyService.changeStatus(companyId, request.status(), request.reason(),
                admin.platformAdminId());
        return ResponseEntity.ok(toResponse(company));
    }

    @GetMapping("/{companyId}/status-history")
    public ResponseEntity<List<StatusChangeResponse>> statusHistory(PlatformAdminContext admin,
                                                                    @PathVariable UUID companyId) {
        List<StatusChangeResponse> history = companyService.statusHistory(companyId).stream()
                .map(change -> new StatusChangeResponse(change.getId(), change.getFromStatus(),
                        change.getToStatus(), change.getReason(), change.getChangedByPlatformAdminId(),
                        change.getChangedAt()))
                .toList();
        return ResponseEntity.ok(history);
    }

    @GetMapping("/{companyId}")
    public ResponseEntity<CompanyResponse> get(CompanyContext context) {
        return ResponseEntity.ok(toResponse(companyService.findById(context.companyId())));
    }

    private CompanyResponse toResponse(Company company) {
        return new CompanyResponse(company.getId(), company.getLegalName(), company.getTradeName(),
                company.getTaxId(), company.getStatus(), company.getCreatedAt(), company.getUpdatedAt());
    }

    public record CreateCompanyRequest(@NotBlank String legalName, String tradeName, @NotBlank String taxId) {
    }

    public record ChangeCompanyStatusRequest(@NotNull CompanyStatus status, @NotBlank String reason) {
    }

    public record StatusChangeResponse(UUID id, CompanyStatus fromStatus, CompanyStatus toStatus, String reason,
                                       UUID changedByPlatformAdminId, Instant changedAt) {
    }

    public record CompanyResponse(UUID id, String legalName, String tradeName, String taxId, CompanyStatus status,
                                   Instant createdAt, Instant updatedAt) {
    }
}
