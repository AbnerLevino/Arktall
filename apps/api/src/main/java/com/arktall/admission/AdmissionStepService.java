package com.arktall.admission;

import com.arktall.admission.exception.AdmissionRuleException;
import com.arktall.admission.exception.InvalidTransitionException;
import com.arktall.admission.requirement.AdmissionRequirement;
import com.arktall.admission.requirement.AdmissionRequirementRepository;
import com.arktall.admission.requirement.RequirementKind;
import com.arktall.admission.requirement.RequirementSection;
import com.arktall.core.audit.AuditAction;
import com.arktall.core.audit.AuditService;
import com.arktall.core.document.Document;
import com.arktall.core.document.DocumentOrigin;
import com.arktall.core.document.DocumentService;
import com.arktall.core.file.FileService;
import com.arktall.core.file.StoredFile;
import com.arktall.core.task.Task;
import com.arktall.core.task.TaskKind;
import com.arktall.core.task.TaskService;
import com.arktall.core.task.TaskStatus;
import com.arktall.membership.MembershipRole;
import com.arktall.shared.authorization.CompanyContext;
import com.arktall.shared.authorization.MemberContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Etapas 3 a 5 do caminho (fatia 5, DEC-RH-99/104/111): exame com resultado, assinaturas com aceite simples e
 * registro com tarefa e recibo. As travas legais moram aqui: ninguém assina sem ASO apto (NR-7) e o RH só aprova um
 * documento gerado aceito pela pessoa ou com a cópia assinada.
 */
@Service
public class AdmissionStepService {

    static final Set<AdmissionStatus> ACTIVE = Set.of(AdmissionStatus.AWAITING_ADMITTEE, AdmissionStatus.IN_REVIEW,
            AdmissionStatus.RETURNED);
    static final String MODULE = "admission";

    private final AdmissionAccess access;
    private final AdmissionItemRepository itemRepository;
    private final AdmissionRequirementRepository requirementRepository;
    private final MedicalExamRepository examRepository;
    private final DocumentService documentService;
    private final FileService fileService;
    private final TaskService taskService;
    private final ContractCombos combos;
    private final AuditService auditService;

    public AdmissionStepService(AdmissionAccess access, AdmissionItemRepository itemRepository,
                                AdmissionRequirementRepository requirementRepository,
                                MedicalExamRepository examRepository, DocumentService documentService,
                                FileService fileService, TaskService taskService, ContractCombos combos,
                                AuditService auditService) {
        this.access = access;
        this.itemRepository = itemRepository;
        this.requirementRepository = requirementRepository;
        this.examRepository = examRepository;
        this.documentService = documentService;
        this.fileService = fileService;
        this.taskService = taskService;
        this.combos = combos;
        this.auditService = auditService;
    }

    // ---------- exame ----------

    @Transactional(readOnly = true)
    public Optional<MedicalExam> exam(Admission admission) {
        return examRepository.findByAdmissionId(admission.getId());
    }

    @Transactional
    public MedicalExam schedule(CompanyContext hr, UUID admissionId, String clinic, Instant scheduledAt) {
        Admission admission = active(hr, admissionId);
        requireExamApplies(admission);
        MedicalExam exam = orNew(admission);
        exam.schedule(clinic == null || clinic.isBlank() ? null : clinic.strip(), scheduledAt, Instant.now());
        examRepository.save(exam);
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("clinic", exam.getClinic());
        details.put("scheduledAt", String.valueOf(scheduledAt));
        auditService.record(hr.companyId(), AdmissionService.actor(hr), AuditAction.SCHEDULE_EXAM,
                AdmissionService.ENTITY, admission.getId(), details);
        return exam;
    }

    /** Resultado do ASO (DEC-RH-111). Apto aprova o ASO enviado; inapto trava as assinaturas. */
    @Transactional
    public MedicalExam recordResult(CompanyContext hr, UUID admissionId, MedicalExam.Result result, String notes) {
        if (result == null) {
            throw new AdmissionRuleException("Informe o resultado: apto ou inapto.");
        }
        Admission admission = active(hr, admissionId);
        AdmissionItem aso = requireExamApplies(admission);
        if (aso.getStatus() != ItemStatus.SUBMITTED && aso.getStatus() != ItemStatus.APPROVED) {
            throw new AdmissionRuleException("Anexe o ASO (a pessoa ou o RH) antes de registrar o resultado.");
        }
        Instant now = Instant.now();
        MedicalExam exam = orNew(admission);
        exam.record(result, notes == null || notes.isBlank() ? null : notes.strip(), hr.membership().getId(), now);
        examRepository.save(exam);
        if (result == MedicalExam.Result.FIT && aso.getStatus() == ItemStatus.SUBMITTED) {
            aso.approve(hr.membership().getId(), now);
            itemRepository.save(aso);
        }
        auditService.record(hr.companyId(), AdmissionService.actor(hr), AuditAction.EXAM_RESULT,
                AdmissionService.ENTITY, admission.getId(), Map.of("result", result.name()));
        return exam;
    }

    /** Ninguém assina sem ASO apto onde o exame se aplica (NR-7, item 7.4.3.1). */
    void requireCanSign(Admission admission) {
        Optional<AdmissionItem> aso = asoItem(admission);
        if (aso.isEmpty() || aso.get().getStatus() == ItemStatus.WAIVED) {
            return;
        }
        boolean fit = exam(admission).map(e -> e.getResult() == MedicalExam.Result.FIT).orElse(false);
        if (!fit) {
            throw new AdmissionRuleException("O exame admissional precisa estar apto antes das assinaturas (NR-7).");
        }
    }

    // ---------- assinaturas ----------

    /** Aceite eletrônico simples do documento gerado pela pessoa (IP, navegador e o documento aceito). */
    @Transactional
    public AdmissionItem sign(MemberContext admittee, UUID itemId) {
        Admission admission = access.forAdmittee(admittee);
        if (!ACTIVE.contains(admission.getStatus())) {
            throw new InvalidTransitionException("A admissão não está aberta para assinaturas.");
        }
        AdmissionItem item = access.item(admission, itemId);
        if (requirement(item).getKind() != RequirementKind.GENERATED_DOCUMENT) {
            throw new AdmissionRuleException("Esse item não é um documento para assinar.");
        }
        Document document = latest(item.getId())
                .filter(d -> d.getOrigin() == DocumentOrigin.GENERATED)
                .orElseThrow(() -> new AdmissionRuleException("O RH ainda não gerou esse documento."));
        requireCanSign(admission);
        AuditService.RequestInfo request = AuditService.currentRequest();
        item.acknowledge(request.ip(), request.userAgent(), document.getId(), Instant.now());
        itemRepository.save(item);
        auditService.record(admission.getCompanyId(), AdmissionService.actor(admittee), AuditAction.ACCEPT_DOCUMENT,
                AdmissionService.ENTITY, admission.getId(), Map.of("itemId", item.getId(), "documentId",
                        document.getId()));
        return item;
    }

    /** Antes de o RH aprovar: ASO só com apto; documento gerado só aceito pela pessoa ou com cópia assinada. */
    void requireApprovable(Admission admission, AdmissionItem item) {
        AdmissionRequirement requirement = requirement(item);
        if (requirement.getSection() == RequirementSection.HEALTH
                && exam(admission).map(e -> e.getResult() != MedicalExam.Result.FIT).orElse(true)) {
            throw new AdmissionRuleException("Registre o resultado do exame (apto) para aprovar o ASO.");
        }
        if (requirement.getKind() == RequirementKind.GENERATED_DOCUMENT) {
            requireCanSign(admission);
            if (awaitingSignature(item, latest(item.getId()))) {
                throw new AdmissionRuleException("A pessoa ainda não aceitou este documento. Peça o aceite dela no "
                        + "Arktall ou anexe a cópia assinada.");
            }
        }
    }

    /** Ids dos itens gerados que esperam o aceite da pessoa (para o caminho e as telas). */
    @Transactional(readOnly = true)
    public Set<UUID> awaitingSignature(List<AdmissionItem> items, Map<UUID, RequirementKind> kinds) {
        List<UUID> generated = items.stream().filter(i -> kinds.get(i.getId()) == RequirementKind.GENERATED_DOCUMENT)
                .filter(i -> i.getStatus() == ItemStatus.SUBMITTED).map(AdmissionItem::getId).toList();
        if (generated.isEmpty()) {
            return Set.of();
        }
        Map<UUID, List<Document>> byItem = documentService.forAdmissionItems(generated).stream()
                .collect(Collectors.groupingBy(Document::getAdmissionItemId));
        return items.stream().filter(i -> generated.contains(i.getId()))
                .filter(i -> awaitingSignature(i, latestOf(byItem.getOrDefault(i.getId(), List.of()))))
                .map(AdmissionItem::getId).collect(Collectors.toSet());
    }

    private static boolean awaitingSignature(AdmissionItem item, Optional<Document> latest) {
        if (latest.isEmpty()) {
            return false;
        }
        Document doc = latest.get();
        return doc.getOrigin() == DocumentOrigin.GENERATED && !Objects.equals(item.getAcknowledgedDocumentId(),
                doc.getId());
    }

    // ---------- registro ----------

    private static Task.Source source(Admission admission) {
        return new Task.Source(MODULE, AdmissionService.ENTITY, admission.getId());
    }

    /** Ao enviar ao contador: abre a tarefa do registro com o prazo da lei, se o tipo tem registro. */
    void openRegistration(CompanyContext hr, Admission admission) {
        ContractCombos.StepRules rules = combos.stepRules(admission.getEmploymentType());
        if (rules.registrationEvent() == null) {
            return;
        }
        LocalDate due = rules.registrationDueDaysBefore() == null ? null
                : admission.getStartDate().minusDays(rules.registrationDueDaysBefore());
        taskService.open(hr.companyId(), TaskKind.ADMISSION_REGISTRATION,
                "Registro " + rules.registrationEvent() + " de " + admission.getInviteeName(), MembershipRole.HR, due,
                source(admission), hr.membership().getId());
    }

    void cancelRegistration(Admission admission) {
        taskService.cancelOpen(admission.getCompanyId(), source(admission), TaskKind.ADMISSION_REGISTRATION);
    }

    @Transactional(readOnly = true)
    public Optional<Task> registration(Admission admission) {
        return taskService.latest(admission.getCompanyId(), source(admission), TaskKind.ADMISSION_REGISTRATION);
    }

    @Transactional(readOnly = true)
    public boolean registrationReceived(Admission admission) {
        return registration(admission).map(t -> t.getStatus() == TaskStatus.DONE).orElse(false);
    }

    /** O recibo do registro volta do contador: o RH anexa e a tarefa fecha (DEC-RH-111). */
    @Transactional
    public Task receipt(CompanyContext hr, UUID admissionId, String originalName, byte[] content) {
        Admission admission = access.forHr(hr, admissionId);
        if (admission.getStatus() != AdmissionStatus.WITH_ACCOUNTANT) {
            throw new InvalidTransitionException("O recibo entra depois de enviar a admissão ao contador.");
        }
        Task task = registration(admission).filter(t -> t.getStatus() == TaskStatus.OPEN)
                .orElseThrow(() -> new AdmissionRuleException("Não há registro esperando recibo nesta admissão."));
        StoredFile file = fileService.storeUpload(hr.companyId(), hr.membership().getPersonId(), originalName,
                content);
        Task done = taskService.complete(task, file.getId(), hr.membership().getId());
        auditService.record(hr.companyId(), AdmissionService.actor(hr), AuditAction.REGISTRATION_RECEIPT,
                AdmissionService.ENTITY, admission.getId(), Map.of("taskId", task.getId(), "fileId", file.getId(),
                        "sha256", file.getSha256()));
        return done;
    }

    /** Concluir exige o recibo quando o tipo tem registro. */
    void requireRegistrationIfApplies(Admission admission) {
        if (combos.stepRules(admission.getEmploymentType()).registrationEvent() != null
                && !registrationReceived(admission)) {
            throw new AdmissionRuleException("Anexe o recibo do registro no eSocial antes de concluir.");
        }
    }

    // ---------- apoio ----------

    private Admission active(CompanyContext hr, UUID admissionId) {
        Admission admission = access.forHr(hr, admissionId);
        if (!ACTIVE.contains(admission.getStatus())) {
            throw new InvalidTransitionException("O exame se registra antes do envio ao contador.");
        }
        return admission;
    }

    private AdmissionItem requireExamApplies(Admission admission) {
        return asoItem(admission).orElseThrow(() -> new AdmissionRuleException(
                "Este tipo de contrato não tem exame admissional nesta empresa."));
    }

    private Optional<AdmissionItem> asoItem(Admission admission) {
        return itemRepository.findByAdmissionId(admission.getId()).stream()
                .filter(i -> requirement(i).getSection() == RequirementSection.HEALTH)
                .findFirst();
    }

    private MedicalExam orNew(Admission admission) {
        return examRepository.findByAdmissionId(admission.getId())
                .orElseGet(() -> new MedicalExam(UUID.randomUUID(), admission.getCompanyId(), admission.getId(),
                        Instant.now()));
    }

    private AdmissionRequirement requirement(AdmissionItem item) {
        return requirementRepository.findById(item.getRequirementId()).orElseThrow();
    }

    private Optional<Document> latest(UUID itemId) {
        return latestOf(documentService.forAdmissionItems(List.of(itemId)));
    }

    private static Optional<Document> latestOf(List<Document> documents) {
        Set<UUID> superseded = documents.stream().map(Document::getSupersedesDocumentId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        return documents.stream().filter(d -> !superseded.contains(d.getId())).reduce((a, b) -> b);
    }
}
