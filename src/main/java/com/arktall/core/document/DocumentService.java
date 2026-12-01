package com.arktall.core.document;

import com.arktall.core.document.exception.DocumentNotFoundException;
import com.arktall.core.file.StoredFile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Documentos imutáveis do núcleo (v2 §8.2, RI-19) e o cálculo da retenção (DA-07). Usado pela admissão agora e pelo
 * desligamento/TI depois.
 */
@Service
public class DocumentService {

    private final DocumentRepository repository;
    private final RetentionPolicyRepository policyRepository;
    private final DocumentTemplateRepository templateRepository;

    public DocumentService(DocumentRepository repository, RetentionPolicyRepository policyRepository,
                           DocumentTemplateRepository templateRepository) {
        this.repository = repository;
        this.policyRepository = policyRepository;
        this.templateRepository = templateRepository;
    }

    /** Documento enviado (arquivo de pessoa). {@code supersedes}: o documento que este corrige, se houver. */
    @Transactional(propagation = Propagation.MANDATORY)
    public Document registerUploaded(UUID companyId, UUID membershipId, String documentTypeCode, StoredFile file,
                                     UUID admissionItemId, UUID supersedes, UUID createdByPersonId) {
        return save(new Document(UUID.randomUUID(), companyId, membershipId, documentTypeCode, DocumentOrigin.UPLOADED,
                file.getId(), null, null, checkSupersedes(supersedes), admissionItemId, LocalDate.now(),
                policyFor(documentTypeCode), createdByPersonId, Instant.now()));
    }

    /** Documento gerado de um modelo: guarda a versão do modelo e os dados usados (data_snapshot). */
    @Transactional(propagation = Propagation.MANDATORY)
    public Document registerGenerated(UUID companyId, UUID membershipId, DocumentTemplate template,
                                      Map<String, Object> dataSnapshot, StoredFile file, UUID admissionItemId,
                                      UUID supersedes, UUID createdByPersonId) {
        return save(new Document(UUID.randomUUID(), companyId, membershipId, template.getDocumentTypeCode(),
                DocumentOrigin.GENERATED, file.getId(), template, dataSnapshot, checkSupersedes(supersedes),
                admissionItemId, LocalDate.now(), policyFor(template.getDocumentTypeCode()), createdByPersonId,
                Instant.now()));
    }

    @Transactional(readOnly = true)
    public DocumentTemplate activeTemplate(String code) {
        return templateRepository.findActiveByCode(code).stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("Modelo de documento não encontrado: " + code));
    }

    @Transactional(readOnly = true)
    public List<Document> forAdmissionItems(Collection<UUID> itemIds) {
        return itemIds.isEmpty() ? List.of() : repository.findByAdmissionItemIdInOrderByCreatedAtAsc(itemIds);
    }

    @Transactional(readOnly = true)
    public List<Document> forMembership(UUID membershipId) {
        return repository.findByMembershipId(membershipId);
    }

    @Transactional(readOnly = true)
    public Document find(UUID companyId, UUID documentId) {
        return repository.findById(documentId).filter(d -> d.getCompanyId().equals(companyId))
                .orElseThrow(DocumentNotFoundException::new);
    }

    /**
     * Marco do desligamento: dá data aos documentos que dependem dele (§8 — "retain_until é calculado quando o marco
     * acontece"). Idempotente: recalcular com a mesma data dá o mesmo resultado.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public int applyTermination(UUID membershipId, LocalDate terminationDate) {
        int changed = 0;
        for (Document document : repository.findByMembershipId(membershipId)) {
            if (document.isDisposed()) {
                continue;
            }
            RetentionPolicy policy = policyRepository.findById(document.getRetentionPolicyId()).orElseThrow();
            LocalDate until = RetentionCalculator.retainUntil(policy, document.getDocumentDate(), terminationDate,
                    terminationDate, null);
            document.applyRetention(policy, terminationDate, until);
            repository.save(document);
            changed++;
        }
        return changed;
    }

    /**
     * Candidato não contratado (admissão cancelada): todos os documentos passam à política de fim da finalidade
     * (LGPD arts. 15 e 16) — ficam elegíveis à revisão de descarte a partir da data.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public int applyEndOfPurpose(UUID membershipId, LocalDate purposeEndDate) {
        RetentionPolicy policy = policyFor(RetentionPolicy.ANY_DOCUMENT);
        int changed = 0;
        for (Document document : repository.findByMembershipId(membershipId)) {
            if (document.isDisposed()) {
                continue;
            }
            document.applyRetention(policy, purposeEndDate, RetentionCalculator.retainUntil(policy,
                    document.getDocumentDate(), null, null, purposeEndDate));
            repository.save(document);
            changed++;
        }
        return changed;
    }

    /**
     * Recalcula a retenção com os marcos conhecidos hoje (sem desligamento): usado na conclusão da admissão. Na
     * tabela atual quase tudo depende de um marco futuro e fica vazio ("guardar enquanto ativo"); a chamada garante
     * que uma política nova do tipo "após a data do documento" já nasça com data. Idempotente.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public int recalculateActive(UUID membershipId) {
        int changed = 0;
        for (Document document : repository.findByMembershipId(membershipId)) {
            if (document.isDisposed()) {
                continue;
            }
            RetentionPolicy policy = policyRepository.findById(document.getRetentionPolicyId()).orElseThrow();
            document.applyRetention(policy, document.getRetentionBasisDate(), RetentionCalculator.retainUntil(
                    policy, document.getDocumentDate(), null, null, null));
            repository.save(document);
            changed++;
        }
        return changed;
    }

    @Transactional(readOnly = true)
    public RetentionPolicy policy(UUID policyId) {
        return policyRepository.findById(policyId).orElseThrow();
    }

    RetentionPolicy policyFor(String documentTypeCode) {
        return policyRepository.findFirstByDocumentTypeCodeAndValidFromLessThanEqualOrderByValidFromDesc(
                        documentTypeCode, LocalDate.now())
                .orElseThrow(() -> new IllegalStateException(
                        "Sem política de retenção para o tipo de documento " + documentTypeCode));
    }

    private Document save(Document document) {
        return repository.save(document);
    }

    private UUID checkSupersedes(UUID supersedes) {
        if (supersedes != null && repository.existsBySupersedesDocumentId(supersedes)) {
            throw new IllegalStateException("Esse documento já foi substituído por outro");
        }
        return supersedes;
    }
}
