package com.arktall.admission;

import com.arktall.admission.exception.AdmissionRuleException;
import com.arktall.admission.exception.InvalidTransitionException;
import com.arktall.admission.requirement.AdmissionRequirement;
import com.arktall.admission.requirement.AdmissionRequirementRepository;
import com.arktall.admission.requirement.RequirementKind;
import com.arktall.core.audit.Actor;
import com.arktall.core.audit.AuditAction;
import com.arktall.core.audit.AuditService;
import com.arktall.core.document.Document;
import com.arktall.core.document.DocumentService;
import com.arktall.core.file.FileService;
import com.arktall.core.file.StoredFile;
import com.arktall.shared.authorization.CompanyContext;
import com.arktall.shared.authorization.MemberContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Arquivos e aceites por item (A6). Cada envio vira um {@code document} imutável; reenviar cria um documento novo
 * que substitui o anterior (RI-19). Aceite eletrônico simples guarda data, IP, navegador e o documento aceito
 * (DEC-RH-69 item 7).
 */
@Service
public class AdmissionFileService {

    private final AdmissionAccess access;
    private final AdmissionFormService formService;
    private final AdmissionItemRepository itemRepository;
    private final AdmissionRequirementRepository requirementRepository;
    private final FileService fileService;
    private final DocumentService documentService;
    private final AuditService auditService;

    public AdmissionFileService(AdmissionAccess access, AdmissionFormService formService,
                                AdmissionItemRepository itemRepository,
                                AdmissionRequirementRepository requirementRepository, FileService fileService,
                                DocumentService documentService, AuditService auditService) {
        this.access = access;
        this.formService = formService;
        this.itemRepository = itemRepository;
        this.requirementRepository = requirementRepository;
        this.fileService = fileService;
        this.documentService = documentService;
        this.auditService = auditService;
    }

    /** O admitido envia o arquivo de um item FILE (foto pela câmera ou PDF). */
    @Transactional
    public Document uploadByAdmittee(MemberContext admittee, UUID itemId, String originalName, byte[] content) {
        Admission admission = formService.editableBy(admittee);
        AdmissionItem item = access.item(admission, itemId);
        AdmissionRequirement requirement = requirement(item);
        if (requirement.getKind() != RequirementKind.FILE) {
            throw new AdmissionRuleException("Esse item não recebe arquivo.");
        }
        item.submit(Instant.now());
        return store(admission, item, requirement, AdmissionService.actor(admittee), originalName, content);
    }

    /**
     * O RH anexa um arquivo no item (DEC-RH-102): o documento que chegou por fora (item FILE) ou a versão assinada
     * de um documento gerado (DEC-RH-69 item 7). Entra na conferência como qualquer envio, com origem "RH".
     */
    @Transactional
    public Document uploadSignedByHr(CompanyContext hr, UUID admissionId, UUID itemId, String originalName,
                                     byte[] content) {
        Admission admission = access.forHr(hr, admissionId);
        if (!AdmissionStateMachine.canGenerate(admission.getStatus())) {
            throw new InvalidTransitionException("Não dá para anexar documentos nesta etapa da admissão.");
        }
        AdmissionItem item = access.item(admission, itemId);
        AdmissionRequirement requirement = requirement(item);
        if (requirement.getKind() == RequirementKind.GENERATED_DOCUMENT) {
            if (latest(item.getId()).isEmpty()) {
                throw new AdmissionRuleException("Gere o documento antes de anexar a versão assinada.");
            }
        } else if (requirement.getKind() != RequirementKind.FILE) {
            throw new AdmissionRuleException("Esse item não recebe arquivo.");
        }
        item.submit(AdmissionItem.SubmittedBy.HR, Instant.now());
        return store(admission, item, requirement, AdmissionService.actor(hr), originalName, content);
    }

    /** Aceite eletrônico simples. Se o item tem modelo, o aceite é do documento gerado mais recente. */
    @Transactional
    public AdmissionItem acknowledge(MemberContext admittee, UUID itemId) {
        Admission admission = formService.editableBy(admittee);
        AdmissionItem item = access.item(admission, itemId);
        AdmissionRequirement requirement = requirement(item);
        if (requirement.getKind() != RequirementKind.ACKNOWLEDGEMENT) {
            throw new AdmissionRuleException("Esse item não é um aceite.");
        }
        UUID documentId = null;
        if (requirement.getTemplateCode() != null) {
            documentId = latest(item.getId()).map(Document::getId).orElseThrow(() -> new AdmissionRuleException(
                    "O RH ainda não gerou esse termo. Você poderá confirmar quando ele estiver disponível."));
        }
        AuditService.RequestInfo request = AuditService.currentRequest();
        item.acknowledge(request.ip(), request.userAgent(), documentId, Instant.now());
        itemRepository.save(item);
        auditService.record(admission.getCompanyId(), AdmissionService.actor(admittee), AuditAction.ACKNOWLEDGE,
                AdmissionService.ENTITY, admission.getId(), documentId == null
                        ? Map.of("itemId", item.getId(), "requirement", requirement.getCode())
                        : Map.of("itemId", item.getId(), "requirement", requirement.getCode(),
                        "documentId", documentId));
        return item;
    }

    /** Documento em vigor do item: o mais recente que ninguém substituiu. */
    @Transactional(readOnly = true)
    public Optional<Document> latest(UUID itemId) {
        List<Document> documents = documentService.forAdmissionItems(List.of(itemId));
        Set<UUID> superseded = documents.stream().map(Document::getSupersedesDocumentId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        return documents.stream().filter(d -> !superseded.contains(d.getId()))
                .reduce((first, second) -> second);
    }

    private Document store(Admission admission, AdmissionItem item, AdmissionRequirement requirement, Actor actor,
                           String originalName, byte[] content) {
        if (admission.getMembershipId() == null) {
            throw new AdmissionRuleException("O admitido ainda não aceitou o convite.");
        }
        StoredFile file = fileService.storeUpload(admission.getCompanyId(), actor.personId(), originalName, content);
        Document document = documentService.registerUploaded(admission.getCompanyId(), admission.getMembershipId(),
                requirement.getDocumentTypeCode(), file, item.getId(), latest(item.getId()).map(Document::getId)
                        .orElse(null), actor.personId());
        itemRepository.save(item);
        auditService.record(admission.getCompanyId(), actor, AuditAction.UPLOAD_FILE, AdmissionService.ENTITY,
                admission.getId(), Map.of("itemId", item.getId(), "requirement", requirement.getCode(),
                        "documentId", document.getId(), "sha256", file.getSha256()));
        return document;
    }

    private AdmissionRequirement requirement(AdmissionItem item) {
        return requirementRepository.findById(item.getRequirementId()).orElseThrow();
    }
}
