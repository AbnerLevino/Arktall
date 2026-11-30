package com.arktall.admission.admission;

import com.arktall.admission.requirement.FormCode;
import com.arktall.admission.requirement.RequirementKind;
import com.arktall.admission.requirement.RequirementSection;
import com.arktall.core.audit.AuditEntry;
import com.arktall.core.audit.AuditService;
import com.arktall.core.document.Document;
import com.arktall.core.document.DocumentOrigin;
import com.arktall.core.document.DocumentService;
import com.arktall.core.file.StoredFile;
import com.arktall.core.file.StoredFileRepository;
import com.arktall.identity.person.PersonDirectory;
import com.arktall.membership.contract.EmploymentType;
import com.arktall.membership.invite.CompanyInvite;
import com.arktall.membership.invite.InviteService;
import com.arktall.membership.membership.MembershipRole;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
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
    private final StoredFileRepository fileRepository;
    private final AuditService auditService;
    private final InviteService inviteService;
    private final PersonDirectory personDirectory;

    public AdmissionViews(AdmissionService admissionService, DocumentService documentService,
                          StoredFileRepository fileRepository, AuditService auditService, InviteService inviteService,
                          PersonDirectory personDirectory) {
        this.admissionService = admissionService;
        this.documentService = documentService;
        this.fileRepository = fileRepository;
        this.auditService = auditService;
        this.inviteService = inviteService;
        this.personDirectory = personDirectory;
    }

    public enum Audience { HR, MANAGER, ADMITTEE }

    public SummaryResponse summary(AdmissionService.Overview overview, Audience audience) {
        Admission a = overview.admission();
        boolean soon = !a.getStatus().isTerminal() && overview.progress().pending() > 0
                && !a.getStartDate().isAfter(LocalDate.now().plusDays(7));
        return new SummaryResponse(a.getId(), a.getInviteeName(), a.getJobTitle(), a.getEmploymentType(),
                a.getDepartmentId(), a.getStartDate(), a.getStatus(), overview.progress(), soon);
    }

    @Transactional(readOnly = true)
    public DetailResponse detail(Admission admission, Audience audience) {
        AdmissionService.Details details = admissionService.details(admission);
        boolean hr = audience == Audience.HR;
        boolean admittee = audience == Audience.ADMITTEE;
        boolean money = audience != Audience.MANAGER;

        List<UUID> itemIds = details.items().stream().map(v -> v.item().getId()).toList();
        List<Document> documents = documentService.forAdmissionItems(itemIds);
        Set<UUID> superseded = documents.stream().map(Document::getSupersedesDocumentId).filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<UUID, StoredFile> files = fileRepository.findAllById(documents.stream().map(Document::getFileId)
                .toList()).stream().collect(Collectors.toMap(StoredFile::getId, Function.identity()));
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
                    audience == Audience.MANAGER ? List.of() : documentsByItem.getOrDefault(item.getId(), List.of())));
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
                hr ? timeline(a) : List.of());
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

    public record SummaryResponse(UUID id, String inviteeName, String jobTitle, EmploymentType employmentType,
                                  UUID departmentId, LocalDate startDate, AdmissionStatus status, Progress progress,
                                  boolean startsSoonWithPending) {
    }

    public record DetailResponse(UUID id, String inviteeName, String inviteeEmail, AdmissionStatus status,
                                 MembershipRole role, EmploymentType employmentType, String jobTitle,
                                 UUID departmentId, UUID managerMembershipId, LocalDate startDate, LocalDate endDate,
                                 BigDecimal salaryAmount, BigDecimal weeklyHours, BigDecimal contractValue,
                                 String firstDayNotes, Instant createdAt, Instant submittedAt, Instant exportedAt,
                                 Instant concludedAt, Instant cancelledAt, String cancelReason,
                                 boolean inviteAccepted, Progress progress, List<SectionResponse> sections,
                                 InviteResponse invite, List<TimelineEntry> timeline) {
    }

    public record SectionResponse(RequirementSection section, List<ItemResponse> items) {
    }

    public record ItemResponse(UUID id, String code, String label, String helpText, RequirementKind kind,
                               FormCode formCode, boolean required, ItemStatus status, String returnComment,
                               String waiveReason, Instant submittedAt, Instant reviewedAt, Instant acknowledgedAt,
                               List<DocumentResponse> documents) {
    }

    public record DocumentResponse(UUID id, String documentTypeCode, DocumentOrigin origin, UUID fileId,
                                   String fileName, String contentType, long sizeBytes, Integer templateVersion,
                                   UUID supersedesDocumentId, boolean superseded, Instant createdAt) {
        static DocumentResponse of(Document d, StoredFile f, boolean superseded) {
            return new DocumentResponse(d.getId(), d.getDocumentTypeCode(), d.getOrigin(), d.getFileId(),
                    f == null ? null : f.getOriginalName(), f == null ? null : f.getContentType(),
                    f == null ? 0 : f.getSizeBytes(), d.getTemplateVersion(), d.getSupersedesDocumentId(),
                    superseded, d.getCreatedAt());
        }
    }

    public record InviteResponse(CompanyInvite.InviteState state, Instant createdAt, Instant expiresAt,
                                 Instant usedAt) {
    }

    public record TimelineEntry(String action, Instant at, String actorName, Map<String, Object> details) {
    }
}
