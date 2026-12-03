package com.arktall.core.document.web;

import com.arktall.core.audit.Actor;
import com.arktall.core.document.Document;
import com.arktall.core.document.DocumentService;
import com.arktall.core.document.RetentionPolicy;
import com.arktall.core.document.RetentionService;
import com.arktall.core.document.web.dto.LegalHoldRequest;
import com.arktall.core.document.web.dto.RetentionResponse;
import com.arktall.membership.MembershipRole;
import com.arktall.shared.authorization.CompanyContext;
import com.arktall.shared.authorization.RequireRole;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Retenção (A9): só o ADMIN revisa elegíveis, liga a guarda legal e aprova o descarte. */
@RestController
@RequestMapping("/api/companies/{companyId}/documents")
public class RetentionController {

    private final RetentionService retentionService;
    private final DocumentService documentService;

    public RetentionController(RetentionService retentionService, DocumentService documentService) {
        this.retentionService = retentionService;
        this.documentService = documentService;
    }

    /** Documentos elegíveis ao descarte (prazo vencido, sem guarda legal), para revisão. */
    @GetMapping("/retention")
    public ResponseEntity<List<RetentionResponse>> eligible(@RequireRole(MembershipRole.ADMIN) CompanyContext context) {
        return ResponseEntity.ok(retentionService.eligible().stream().map(this::toResponse).toList());
    }

    @PutMapping("/{documentId}/legal-hold")
    public ResponseEntity<RetentionResponse> legalHold(@RequireRole(MembershipRole.ADMIN) CompanyContext context,
                                                       @PathVariable UUID documentId,
                                                       @Valid @RequestBody LegalHoldRequest request) {
        return ResponseEntity.ok(toResponse(retentionService.setLegalHold(context.companyId(), actor(context),
                documentId, request.hold(), request.reason())));
    }

    @PostMapping("/{documentId}/dispose")
    public ResponseEntity<RetentionResponse> dispose(@RequireRole(MembershipRole.ADMIN) CompanyContext context,
                                                     @PathVariable UUID documentId) {
        return ResponseEntity.ok(toResponse(retentionService.dispose(context.companyId(), actor(context),
                documentId)));
    }

    private RetentionResponse toResponse(Document d) {
        RetentionPolicy policy = documentService.policy(d.getRetentionPolicyId());
        return new RetentionResponse(d.getId(), d.getMembershipId(), d.getDocumentTypeCode(), policy.getCode(),
                policy.getLegalBasis(), policy.getStatus(), d.getDocumentDate(), d.getRetainUntil(), d.isLegalHold(),
                d.getDisposalEligibleAt(), d.getDisposedAt());
    }

    private static Actor actor(CompanyContext context) {
        return new Actor(context.personId(), context.membership().getId());
    }
}
