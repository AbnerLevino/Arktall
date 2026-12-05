package com.arktall.admission.web;

import com.arktall.admission.Admission;
import com.arktall.admission.AdmissionItem;
import com.arktall.admission.AdmissionService;
import com.arktall.admission.ContractCombos;
import com.arktall.admission.AdmissionStepService;
import com.arktall.admission.web.dto.ExamResponse;
import com.arktall.admission.web.dto.RegistrationResponse;
import com.arktall.admission.ItemView;
import com.arktall.admission.Journey;
import com.arktall.admission.JourneyCalculator;
import com.arktall.admission.requirement.RequirementSection;
import com.arktall.admission.web.dto.DetailResponse;
import com.arktall.admission.web.dto.DocumentResponse;
import com.arktall.admission.web.dto.InviteResponse;
import com.arktall.admission.web.dto.ItemResponse;
import com.arktall.admission.web.dto.SectionResponse;
import com.arktall.admission.web.dto.SummaryResponse;
import com.arktall.admission.web.dto.TimelineEntry;
import com.arktall.core.audit.AuditEntry;
import com.arktall.core.audit.AuditService;
import com.arktall.core.document.Document;
import com.arktall.core.document.DocumentService;
import com.arktall.core.file.StoredFile;
import com.arktall.core.file.FileService;
import com.arktall.identity.person.PersonDirectory;
import com.arktall.membership.invite.CompanyInvite;
import com.arktall.membership.invite.InviteService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Monta as respostas da admissão conforme quem vê (DTOs explícitos, nunca entidades). {@link Audience}:
 * <ul>
 *   <li>HR — tudo, menos dado sensível (que tem endpoint próprio e auditado);</li>
 *   <li>MANAGER — sem salário/valor, sem e-mail, sem comentários de revisão, sem linha do tempo (RN-07);</li>
 *   <li>ADMITTEE — a própria admissão, sem a linha do tempo interna.</li>
 * </ul>
 */
@Component
public class AdmissionViews {

    private final AdmissionService admissionService;
    private final DocumentService documentService;
    private final FileService fileService;
    private final AuditService auditService;
    private final InviteService inviteService;
    private final PersonDirectory personDirectory;
    private final ContractCombos combos;
    private final AdmissionStepService steps;

    public AdmissionViews(AdmissionService admissionService, DocumentService documentService,
                          FileService fileService, AuditService auditService, InviteService inviteService,
                          PersonDirectory personDirectory, ContractCombos combos, AdmissionStepService steps) {
        this.admissionService = admissionService;
        this.documentService = documentService;
        this.fileService = fileService;
        this.auditService = auditService;
        this.inviteService = inviteService;
        this.personDirectory = personDirectory;
        this.combos = combos;
        this.steps = steps;
    }

    public enum Audience { HR, MANAGER, ADMITTEE }

    public SummaryResponse summary(AdmissionService.Overview overview, Audience audience) {
        Admission a = overview.admission();
        boolean soon = !a.getStatus().isTerminal() && overview.progress().pending() > 0
                && !a.getStartDate().isAfter(LocalDate.now().plusDays(7));
        return new SummaryResponse(a.getId(), a.getInviteeName(), a.getJobTitle(), a.getEmploymentType(),
                a.getDepartmentId(), a.getStartDate(), a.getStatus(), overview.progress(), soon, a.getGroupId());
    }

    @Transactional(readOnly = true)
    public DetailResponse detail(Admission admission, Audience audience) {
        AdmissionService.Details details = admissionService.details(admission);
        boolean hr = audience == Audience.HR;
        boolean admittee = audience == Audience.ADMITTEE;
        boolean money = audience != Audience.MANAGER;
        Set<UUID> awaiting = awaiting(details);

        List<UUID> itemIds = details.items().stream().map(v -> v.item().getId()).toList();
        List<Document> documents = documentService.forAdmissionItems(itemIds);
        Set<UUID> superseded = documents.stream().map(Document::getSupersedesDocumentId).filter(Objects::nonNull)
                .collect(Collectors.toSet());
        List<UUID> fileIds = documents.stream().map(Document::getFileId).toList();
        Map<UUID, StoredFile> files = fileService.findAll(admission.getCompanyId(), fileIds).stream()
                .collect(Collectors.toMap(StoredFile::getId, Function.identity()));
        Map<UUID, List<DocumentResponse>> documentsByItem = documents.stream()
                .collect(Collectors.groupingBy(Document::getAdmissionItemId, LinkedHashMap::new,
                        Collectors.mapping(d -> DocumentResponse.of(d, files.get(d.getFileId()),
                                superseded.contains(d.getId())), Collectors.toList())));

        Map<RequirementSection, List<ItemResponse>> bySection = new LinkedHashMap<>();
        for (ItemView view : details.items()) {
            AdmissionItem item = view.item();
            bySection.computeIfAbsent(view.requirement().getSection(), s -> new ArrayList<>()).add(new ItemResponse(
                    item.getId(), view.requirement().getCode(), view.requirement().getLabel(),
                    view.requirement().getHelpText(), view.requirement().getKind(), view.requirement().getFormCode(),
                    item.isRequired(), item.getStatus(),
                    audience == Audience.MANAGER ? null : item.getReturnComment(),
                    hr ? item.getWaiveReason() : null, item.getSubmittedAt(), item.getReviewedAt(),
                    item.getAcknowledgedAt(),
                    audience == Audience.MANAGER ? List.of() : documentsByItem.getOrDefault(item.getId(), List.of()),
                    hr ? item.getReturnDraft() : null, item.getSubmittedBy(), awaiting.contains(item.getId())));
        }
        List<SectionResponse> sections = Arrays.stream(RequirementSection.values())
                .filter(bySection::containsKey)
                .map(s -> new SectionResponse(s, bySection.get(s)))
                .toList();

        Admission a = admission;
        InviteResponse invite = null;
        if (hr) {
            CompanyInvite latest = inviteService.forSubject(a.getCompanyId(), a.getId()).stream().findFirst()
                    .orElse(null);
            invite = latest == null ? null : new InviteResponse(latest.stateAt(Instant.now()), latest.getCreatedAt(),
                    latest.getExpiresAt(), latest.getUsedAt());
        }
        return new DetailResponse(a.getId(), a.getInviteeName(), hr ? a.getInviteeEmail() : null, a.getStatus(),
                a.getRole(), a.getEmploymentType(), a.getJobTitle(), a.getDepartmentId(), a.getManagerMembershipId(),
                a.getStartDate(), a.getEndDate(), money ? a.getSalaryAmount() : null, a.getWeeklyHours(),
                money ? a.getContractValue() : null, a.getFirstDayNotes(), a.getCreatedAt(), a.getSubmittedAt(),
                a.getExportedAt(), a.getConcludedAt(), a.getCancelledAt(), hr || admittee ? a.getCancelReason() : null,
                a.getMembershipId() != null, details.progress(), sections, invite,
                hr ? timeline(a) : List.of(), journey(details), a.getJobPositionId(), a.getJobLevel(),
                a.getGroupId(), exam(a, audience), registration(a, hr));
    }

    /** O caminho da admissão (DEC-RH-99): calculado do estado, igual para todos os públicos. */
    public Journey journey(AdmissionService.Details details) {
        Admission a = details.admission();
        Set<UUID> awaiting = awaiting(details);
        List<JourneyCalculator.ItemFact> facts = details.items().stream()
                .map(v -> new JourneyCalculator.ItemFact(v.requirement().getSection(), v.requirement().getKind(),
                        v.item().isRequired(), v.item().getStatus(), awaiting.contains(v.item().getId())))
                .toList();
        return JourneyCalculator.calculate(new JourneyCalculator.Input(a.getStatus(), a.getEmploymentType(),
                a.getStartDate(), a.getMembershipId() != null, facts, combos.stepRules(a.getEmploymentType()),
                steps.registrationReceived(a), LocalDate.now()));
    }

    private Set<UUID> awaiting(AdmissionService.Details details) {
        Map<UUID, com.arktall.admission.requirement.RequirementKind> kinds = details.items().stream()
                .collect(Collectors.toMap(v -> v.item().getId(), v -> v.requirement().getKind()));
        return steps.awaitingSignature(details.items().stream().map(v -> v.item()).toList(), kinds);
    }

    /** Exame: o RH e a pessoa veem data e clínica; o resultado é do RH e da pessoa, nunca do gestor (dado de saúde). */
    private ExamResponse exam(Admission a, Audience audience) {
        return steps.exam(a).map(e -> new ExamResponse(e.getClinic(), e.getScheduledAt(),
                audience == Audience.MANAGER ? null : e.getResult(), audience == Audience.HR ? e.getNotes() : null,
                e.getResultAt())).orElse(null);
    }

    private RegistrationResponse registration(Admission a, boolean hr) {
        if (!hr) {
            return null;
        }
        ContractCombos.StepRules rules = combos.stepRules(a.getEmploymentType());
        if (rules.registrationEvent() == null) {
            return null;
        }
        return steps.registration(a).map(t -> new RegistrationResponse(rules.registrationEvent(), t.getId(),
                t.getStatus(), t.getDueDate(), t.getEvidenceFileId(), t.getCompletedAt()))
                .orElse(new RegistrationResponse(rules.registrationEvent(), null, null, null, null, null));
    }

    private List<TimelineEntry> timeline(Admission admission) {
        List<AuditEntry> entries = auditService.trail(admission.getCompanyId(), AdmissionService.ENTITY,
                admission.getId());
        Map<UUID, String> names = new LinkedHashMap<>();
        entries.stream().map(AuditEntry::getActorPersonId).filter(Objects::nonNull).distinct()
                .forEach(id -> names.put(id, personDirectory.find(id)
                        .map(p -> p.getName() != null ? p.getName() : p.getEmail()).orElse(null)));
        return entries.stream()
                .map(e -> new TimelineEntry(e.getAction(), e.getOccurredAt(), names.get(e.getActorPersonId()),
                        e.getDetails()))
                .toList();
    }
}
