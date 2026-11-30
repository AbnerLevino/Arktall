package com.arktall.core.document;

import com.arktall.core.audit.Actor;
import com.arktall.core.audit.AuditAction;
import com.arktall.core.audit.AuditService;
import com.arktall.core.file.FileService;
import com.arktall.shared.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Retenção na prática (A9; ADMISSAO-TECNICO §8, DEC-RH-69 item 6). O sistema calcula e SINALIZA; nunca apaga
 * sozinho na v1. A rotina diária marca como elegível o que passou do prazo sem guarda legal; o ADMIN revisa e
 * aprova o descarte (o conteúdo sai do armazenamento, os metadados ficam). Guarda legal suspende tudo.
 */
@Service
public class RetentionService {

    public static final String ENTITY = "document";

    private final DocumentRepository repository;
    private final FileService fileService;
    private final AuditService auditService;

    public RetentionService(DocumentRepository repository, FileService fileService, AuditService auditService) {
        this.repository = repository;
        this.fileService = fileService;
        this.auditService = auditService;
    }

    /** Rotina diária, numa empresa (o RLS dela já ligado pelo CompanyScopedRunner). Idempotente. */
    @Transactional(propagation = Propagation.MANDATORY)
    public int markEligible(UUID companyId, LocalDate today) {
        List<Document> due = repository
                .findByDisposedAtIsNullAndLegalHoldFalseAndDisposalEligibleAtIsNullAndRetainUntilBefore(today);
        Instant now = Instant.now();
        for (Document document : due) {
            document.markDisposalEligible(now);
            repository.save(document);
            auditService.record(companyId, Actor.SYSTEM, AuditAction.DISPOSAL_ELIGIBLE, ENTITY, document.getId(),
                    Map.of("retainUntil", document.getRetainUntil()));
        }
        return due.size();
    }

    @Transactional(readOnly = true)
    public List<Document> eligible() {
        return repository.findByDisposedAtIsNullAndDisposalEligibleAtIsNotNullOrderByRetainUntilAsc();
    }

    /** Liga ou desliga a guarda legal (ex.: ação trabalhista). Motivo obrigatório, auditado. */
    @Transactional
    public Document setLegalHold(UUID companyId, Actor admin, UUID documentId, boolean hold, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new RetentionException("Informe o motivo da guarda legal.");
        }
        Document document = find(companyId, documentId);
        if (document.isDisposed()) {
            throw new RetentionException("Esse documento já foi descartado.");
        }
        document.setLegalHold(hold);
        repository.save(document);
        auditService.record(companyId, admin, hold ? AuditAction.LEGAL_HOLD_ON : AuditAction.LEGAL_HOLD_OFF, ENTITY,
                document.getId(), Map.of("reason", reason.strip()));
        return document;
    }

    /** Descarte aprovado pelo ADMIN: só elegível, vencido e sem guarda legal. */
    @Transactional
    public Document dispose(UUID companyId, Actor admin, UUID documentId) {
        Document document = find(companyId, documentId);
        if (document.isDisposed()) {
            throw new RetentionException("Esse documento já foi descartado.");
        }
        if (document.isLegalHold()) {
            throw new RetentionException("Documento com guarda legal não pode ser descartado.");
        }
        if (document.getDisposalEligibleAt() == null || document.getRetainUntil() == null
                || !document.getRetainUntil().isBefore(LocalDate.now())) {
            throw new RetentionException("O prazo de guarda desse documento ainda não terminou.");
        }
        fileService.deleteContent(fileService.find(companyId, document.getFileId()));
        document.markDisposed(admin.membershipId(), Instant.now());
        repository.save(document);
        auditService.record(companyId, admin, AuditAction.DISPOSE, ENTITY, document.getId(),
                Map.of("documentType", document.getDocumentTypeCode(), "retainUntil", document.getRetainUntil()));
        return document;
    }

    private Document find(UUID companyId, UUID documentId) {
        return repository.findById(documentId).filter(d -> d.getCompanyId().equals(companyId))
                .orElseThrow(DocumentNotFoundException::new);
    }

    public static class RetentionException extends ApiException {
        public RetentionException(String message) {
            super(HttpStatus.CONFLICT, message);
        }
    }
}
