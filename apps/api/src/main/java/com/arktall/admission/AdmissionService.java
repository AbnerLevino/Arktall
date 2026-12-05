package com.arktall.admission;

import com.arktall.admission.exception.AdmissionNotFoundException;
import com.arktall.admission.exception.AdmissionRuleException;
import com.arktall.admission.exception.InvalidTransitionException;
import com.arktall.admission.requirement.AdmissionRequirement;
import com.arktall.admission.requirement.AdmissionRequirementRepository;
import com.arktall.admission.requirement.RequirementCatalog;
import com.arktall.company.department.DepartmentService;
import com.arktall.core.audit.Actor;
import com.arktall.company.position.JobLevel;
import com.arktall.company.position.JobPosition;
import com.arktall.company.position.JobPositionService;
import com.arktall.core.audit.AuditAction;
import com.arktall.core.audit.AuditService;
import com.arktall.identity.person.PersonDirectory;
import com.arktall.membership.Membership;
import com.arktall.membership.MembershipRepository;
import com.arktall.membership.MembershipRole;
import com.arktall.membership.MembershipService;
import com.arktall.membership.contract.ContractService;
import com.arktall.membership.contract.ContractTerms;
import com.arktall.membership.invite.InviteService;
import com.arktall.shared.authorization.CompanyContext;
import com.arktall.shared.authorization.MemberContext;
import com.arktall.shared.events.DomainEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Admissão (ADMISSAO-TECNICO §4): iniciar com termos propostos e convite, ligar o admitido no aceite, envio pelo
 * admitido e revisão item a item pelo RH. Formulários, arquivos, aceites, geração, exportação, conclusão e
 * cancelamento ficam nos serviços irmãos deste pacote, sempre passando pela {@link AdmissionStateMachine}.
 */
@Service
public class AdmissionService {

    public static final String ENTITY = "admission";
    static final String GROUP_ENTITY = "admission_group";

    private final AdmissionRepository admissionRepository;
    private final AdmissionItemRepository itemRepository;
    private final AdmissionRequirementRepository requirementRepository;
    private final RequirementCatalog catalog;
    private final InviteService inviteService;
    private final DepartmentService departmentService;
    private final MembershipService membershipService;
    private final MembershipRepository membershipRepository;
    private final PersonDirectory personDirectory;
    private final AuditService auditService;
    private final DomainEventPublisher events;
    private final AdmissionAccess access;
    private final ContractCombos combos;
    private final JobPositionService positions;
    private final AdmissionGroupRepository groupRepository;
    private final AdmissionStepService steps;

    public AdmissionService(AdmissionRepository admissionRepository, AdmissionItemRepository itemRepository,
                            AdmissionRequirementRepository requirementRepository, RequirementCatalog catalog,
                            InviteService inviteService, DepartmentService departmentService,
                            MembershipService membershipService, MembershipRepository membershipRepository,
                            PersonDirectory personDirectory, AuditService auditService, DomainEventPublisher events,
                            AdmissionAccess access, ContractCombos combos, JobPositionService positions,
                            AdmissionGroupRepository groupRepository, AdmissionStepService steps) {
        this.admissionRepository = admissionRepository;
        this.itemRepository = itemRepository;
        this.requirementRepository = requirementRepository;
        this.catalog = catalog;
        this.inviteService = inviteService;
        this.departmentService = departmentService;
        this.membershipService = membershipService;
        this.membershipRepository = membershipRepository;
        this.personDirectory = personDirectory;
        this.auditService = auditService;
        this.events = events;
        this.access = access;
        this.combos = combos;
        this.positions = positions;
        this.groupRepository = groupRepository;
        this.steps = steps;
    }

    /**
     * Inicia a admissão (passo 2 da §4.1): grava os termos propostos, gera os itens a partir do catálogo do tipo de
     * contrato e emite o convite. Devolve o link uma única vez.
     */
    @Transactional
    public Started start(CompanyContext hr, StartAdmission command) {
        UUID companyId = hr.companyId();
        String email = command.inviteeEmail().strip();
        ContractService.validate(command.terms(), command.startDate());
        if (command.departmentId() != null) {
            departmentService.findInCompany(companyId, command.departmentId());
        }
        if (command.managerMembershipId() != null) {
            Membership manager = membershipService.findInCompany(companyId, command.managerMembershipId());
            if (!manager.isActive() || !manager.isEmployee()) {
                throw new AdmissionRuleException("O gestor informado não é colaborador ativo da empresa.");
            }
        }
        if (command.role() == MembershipRole.ADMIN && hr.membership().getRole() != MembershipRole.ADMIN) {
            throw new AdmissionRuleException("Só um administrador pode admitir alguém como administrador.");
        }
        personDirectory.findIdByEmail(email)
                .flatMap(personId -> membershipRepository.findByPersonIdAndCompanyIdAndEndDateIsNull(personId,
                        companyId))
                .filter(Membership::isEmployee)
                .ifPresent(m -> {
                    throw new AdmissionRuleException(
                            "Essa pessoa já faz parte da equipe. Para mudar o contrato, use a troca de contrato.");
                });
        boolean openForEmail = admissionRepository.findByCompanyIdOrderByStartDateAsc(companyId).stream()
                .anyMatch(a -> !a.getStatus().isTerminal() && a.getInviteeEmail().equalsIgnoreCase(email));
        if (openForEmail) {
            throw new AdmissionRuleException("Já existe uma admissão em andamento para esse e-mail.");
        }

        // O combo do tipo de contrato (DEC-RH-100): precisa estar ligado na empresa, e só as etapas ativas geram itens.
        ContractCombos.Combo combo = combos.combo(companyId, command.terms().employmentType());
        if (!combo.enabled()) {
            throw new AdmissionRuleException("Este tipo de contrato não está ligado na empresa. Ligue o combo em "
                    + "Configurações do RH.");
        }
        JobPosition position = command.jobPositionId() == null ? null
                : positions.findActive(companyId, command.jobPositionId());

        Instant now = Instant.now();
        Admission admission = admissionRepository.save(new Admission(UUID.randomUUID(), companyId,
                command.inviteeName().strip(), email, command.role() == null ? MembershipRole.MEMBER : command.role(),
                command.terms(), command.departmentId(), command.managerMembershipId(), command.startDate(),
                command.firstDayNotes(), hr.membership().getId(), now));
        admission.assignPosition(position == null ? null : position.getId(),
                position == null ? null : position.getName(), command.jobLevel());
        List<AdmissionRequirement> requirements = combo.requirements();
        requirements.forEach(requirement -> itemRepository.save(new AdmissionItem(UUID.randomUUID(), companyId,
                admission.getId(), requirement, now)));
        InviteService.IssuedInvite invite = inviteService.issueForAdmission(companyId, admission.getId(), email,
                admission.getInviteeName(), hr.membership().getId());

        Actor actor = actor(hr);
        auditService.record(companyId, actor, AuditAction.CREATE, ENTITY, admission.getId(),
                Map.of("employmentType", admission.getEmploymentType(), "items", requirements.size()));
        auditService.record(companyId, actor, AuditAction.INVITE, ENTITY, admission.getId(),
                Map.of("inviteId", invite.invite().getId()));
        events.publish(companyId, AdmissionEvents.STARTED, AdmissionEvents.AGGREGATE, admission.getId(),
                payload(admission));
        return new Started(admission, invite.link(), invite.invite().getExpiresAt());
    }

    /**
     * Turma (DEC-RH-101): várias admissões com os mesmos termos, numa transação só — ou todas nascem, ou nenhuma.
     * Cada pessoa ganha a sua admissão, o seu convite e o seu caminho; a turma só as amarra.
     */
    @Transactional
    public GroupStarted startGroup(CompanyContext hr, String name, StartAdmission terms, List<GroupPerson> people) {
        if (name == null || name.isBlank()) {
            throw new AdmissionRuleException("Dê um nome à turma.");
        }
        if (people == null || people.size() < 2) {
            throw new AdmissionRuleException("Uma turma tem ao menos duas pessoas; para uma só, use a admissão comum.");
        }
        long distinct = people.stream().map(p -> p.email() == null ? "" : p.email().strip().toLowerCase())
                .distinct().count();
        if (distinct < people.size()) {
            throw new AdmissionRuleException("Há e-mails repetidos na turma.");
        }
        AdmissionGroup group = groupRepository.save(new AdmissionGroup(UUID.randomUUID(), hr.companyId(),
                name.strip(), terms.terms().employmentType(), terms.startDate(), hr.membership().getId(),
                Instant.now()));
        List<Started> started = people.stream().map(person -> {
            Started s = start(hr, terms.forPerson(person.name(), person.email(), person.startDate()));
            s.admission().joinGroup(group.getId());
            return s;
        }).toList();
        auditService.record(hr.companyId(), actor(hr), AuditAction.CREATE, GROUP_ENTITY, group.getId(),
                Map.of("name", group.getName(), "people", started.size()));
        return new GroupStarted(group, started);
    }

    @Transactional(readOnly = true)
    public GroupOverview group(CompanyContext viewer, UUID groupId) {
        AdmissionGroup group = groupRepository.findByIdAndCompanyId(groupId, viewer.companyId())
                .orElseThrow(() -> new AdmissionNotFoundException());
        List<Overview> admissions = list(viewer, null).stream()
                .filter(o -> groupId.equals(o.admission().getGroupId())).toList();
        return new GroupOverview(group, admissions);
    }

    /** Gera um link novo (o anterior deixa de valer). Só antes de o admitido aceitar. */
    @Transactional
    public Started reissueInvite(CompanyContext hr, UUID admissionId) {
        Admission admission = access.forHr(hr, admissionId);
        if (admission.getMembershipId() != null || admission.getStatus().isTerminal()) {
            throw new AdmissionRuleException("O convite já foi aceito ou a admissão foi encerrada.");
        }
        InviteService.IssuedInvite invite = inviteService.issueForAdmission(hr.companyId(), admission.getId(),
                admission.getInviteeEmail(), admission.getInviteeName(), hr.membership().getId());
        auditService.record(hr.companyId(), actor(hr), AuditAction.INVITE, ENTITY, admission.getId(),
                Map.of("inviteId", invite.invite().getId(), "reissued", true));
        return new Started(admission, invite.link(), invite.invite().getExpiresAt());
    }

    /** Chamado pelo aceite do convite (mesma transação): liga o vínculo CANDIDATE à admissão. */
    @Transactional
    public void linkAcceptedInvite(UUID admissionId, Membership membership) {
        Admission admission = admissionRepository.findById(admissionId)
                .filter(a -> a.getCompanyId().equals(membership.getCompanyId()))
                .orElseThrow(AdmissionNotFoundException::new);
        if (admission.getStatus().isTerminal()) {
            throw new AdmissionRuleException("Essa admissão foi encerrada.");
        }
        admission.linkMembership(membership.getId(), Instant.now());
        admissionRepository.save(admission);
        auditService.record(admission.getCompanyId(), new Actor(membership.getPersonId(), membership.getId()),
                AuditAction.ACCEPT_INVITE, ENTITY, admission.getId(), Map.of());
    }

    @Transactional(readOnly = true)
    public List<Overview> list(CompanyContext viewer, AdmissionStatus status) {
        List<Admission> admissions = access.visibleTo(viewer).stream()
                .filter(a -> status == null || a.getStatus() == status)
                .toList();
        Map<UUID, List<AdmissionItem>> items = itemRepository.findByAdmissionIdIn(
                        admissions.stream().map(Admission::getId).toList()).stream()
                .collect(Collectors.groupingBy(AdmissionItem::getAdmissionId));
        return admissions.stream()
                .map(a -> new Overview(a, Progress.of(items.getOrDefault(a.getId(), List.of()))))
                .toList();
    }

    @Transactional(readOnly = true)
    public Details details(Admission admission) {
        List<AdmissionItem> items = itemRepository.findByAdmissionId(admission.getId());
        Map<UUID, AdmissionRequirement> requirements = requirementRepository.findAllById(
                        items.stream().map(AdmissionItem::getRequirementId).toList()).stream()
                .collect(Collectors.toMap(AdmissionRequirement::getId, Function.identity()));
        List<ItemView> views = items.stream()
                .map(item -> new ItemView(item, requirements.get(item.getRequirementId())))
                .sorted(ItemView.ORDER)
                .toList();
        return new Details(admission, views, Progress.of(items));
    }

    // ---- admitido ----

    /** O admitido envia para revisão: todos os itens obrigatórios dele precisam estar enviados (ou resolvidos). */
    @Transactional
    public Admission submit(MemberContext admittee) {
        Admission admission = access.forAdmittee(admittee);
        Details details = details(admission);
        List<String> missing = details.items().stream()
                .filter(v -> v.item().isRequired() && v.requirement().getKind().filledByAdmittee())
                .filter(v -> v.item().getStatus() == ItemStatus.PENDING || v.item().getStatus() == ItemStatus.RETURNED)
                .map(v -> v.requirement().getLabel())
                .toList();
        if (!missing.isEmpty()) {
            throw new AdmissionRuleException("Ainda falta: " + String.join(", ", missing) + ".");
        }
        admission.apply(AdmissionAction.SUBMIT, Instant.now());
        admissionRepository.save(admission);
        auditService.record(admittee.companyId(), actor(admittee), AuditAction.SUBMIT, ENTITY, admission.getId(),
                Map.of());
        return admission;
    }

    // ---- revisão pelo RH ----

    @Transactional
    public AdmissionItem approveItem(CompanyContext hr, UUID admissionId, UUID itemId) {
        ReviewTarget target = reviewTarget(hr, admissionId, itemId);
        steps.requireApprovable(target.admission(), target.item());
        target.item().approve(hr.membership().getId(), Instant.now());
        return saveReview(hr, target, AuditAction.APPROVE, Map.of());
    }

    /** Devolve com comentário obrigatório; a admissão vai para RETURNED e o admitido é avisado (evento). */
    @Transactional
    public AdmissionItem returnItem(CompanyContext hr, UUID admissionId, UUID itemId, String comment) {
        requireText(comment, "Escreva o que precisa ser corrigido.");
        ReviewTarget target = reviewTarget(hr, admissionId, itemId);
        Instant now = Instant.now();
        target.item().returnWith(comment.strip(), hr.membership().getId(), now);
        if (target.admission().getStatus() != AdmissionStatus.AWAITING_ADMITTEE) {
            target.admission().apply(AdmissionAction.RETURN_ITEM, now);
            admissionRepository.save(target.admission());
        }
        events.publish(hr.companyId(), AdmissionEvents.ITEM_RETURNED, AdmissionEvents.AGGREGATE,
                target.admission().getId(), Map.of("admissionId", target.admission().getId().toString(),
                        "itemId", target.item().getId().toString(),
                        "membershipId", String.valueOf(target.admission().getMembershipId())));
        return saveReview(hr, target, AuditAction.RETURN, Map.of("comment", comment.strip()));
    }

    /** Dispensa com motivo obrigatório (fica na auditoria). */
    @Transactional
    public AdmissionItem waiveItem(CompanyContext hr, UUID admissionId, UUID itemId, String reason) {
        requireText(reason, "Informe o motivo da dispensa.");
        ReviewTarget target = reviewTarget(hr, admissionId, itemId);
        target.item().waive(reason.strip(), hr.membership().getId(), Instant.now());
        return saveReview(hr, target, AuditAction.WAIVE, Map.of("reason", reason.strip()));
    }

    private ReviewTarget reviewTarget(CompanyContext hr, UUID admissionId, UUID itemId) {
        Admission admission = access.forHr(hr, admissionId);
        if (!AdmissionStateMachine.canReview(admission.getStatus())) {
            throw new InvalidTransitionException("A admissão não está em revisão.");
        }
        AdmissionItem item = access.item(admission, itemId);
        return new ReviewTarget(admission, item);
    }

    private AdmissionItem saveReview(CompanyContext hr, ReviewTarget target, AuditAction action,
                                     Map<String, ?> details) {
        AdmissionItem saved = itemRepository.save(target.item());
        Map<String, Object> all = new LinkedHashMap<>(details);
        all.put("itemId", saved.getId());
        all.put("requirement", requirementRepository.findById(saved.getRequirementId())
                .map(AdmissionRequirement::getCode).orElse(null));
        auditService.record(hr.companyId(), actor(hr), action, ENTITY, target.admission().getId(), all);
        return saved;
    }

    static void requireText(String text, String message) {
        if (text == null || text.isBlank()) {
            throw new AdmissionRuleException(message);
        }
    }

    static Actor actor(CompanyContext context) {
        return new Actor(context.personId(), context.membership().getId());
    }

    static Actor actor(MemberContext context) {
        return new Actor(context.personId(), context.membership().getId());
    }

    static Map<String, Object> payload(Admission admission) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("admissionId", admission.getId().toString());
        payload.put("employmentType", admission.getEmploymentType().name());
        payload.put("startDate", admission.getStartDate().toString());
        if (admission.getDepartmentId() != null) {
            payload.put("departmentId", admission.getDepartmentId().toString());
        }
        if (admission.getMembershipId() != null) {
            payload.put("membershipId", admission.getMembershipId().toString());
        }
        return payload;
    }

    public record StartAdmission(String inviteeName, String inviteeEmail, MembershipRole role, ContractTerms terms,
                                 UUID departmentId, UUID managerMembershipId, LocalDate startDate,
                                 String firstDayNotes, UUID jobPositionId, JobLevel jobLevel) {

        StartAdmission forPerson(String name, String email, LocalDate personStartDate) {
            return new StartAdmission(name, email, role, terms, departmentId, managerMembershipId,
                    personStartDate == null ? startDate : personStartDate, firstDayNotes, jobPositionId, jobLevel);
        }
    }

    /** Uma pessoa da turma; a data de início é opcional (vazia = a da turma). */
    public record GroupPerson(String name, String email, LocalDate startDate) {
    }

    public record GroupStarted(AdmissionGroup group, List<Started> admissions) {
    }

    public record GroupOverview(AdmissionGroup group, List<Overview> admissions) {
    }

    public record Started(Admission admission, String inviteLink, Instant inviteExpiresAt) {
    }

    public record Overview(Admission admission, Progress progress) {
    }

    public record Details(Admission admission, List<ItemView> items, Progress progress) {
    }

    private record ReviewTarget(Admission admission, AdmissionItem item) {
    }
}
