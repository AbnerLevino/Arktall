package com.arktall.admission;

import com.arktall.admission.exception.AdmissionRuleException;
import com.arktall.admission.exception.InvalidTransitionException;
import com.arktall.admission.requirement.AdmissionRequirement;
import com.arktall.admission.requirement.AdmissionRequirementRepository;
import com.arktall.admission.requirement.RequirementKind;
import com.arktall.company.Company;
import com.arktall.company.CompanyService;
import com.arktall.company.department.DepartmentService;
import com.arktall.core.audit.AuditAction;
import com.arktall.core.audit.AuditService;
import com.arktall.core.document.Document;
import com.arktall.core.document.DocumentRenderer;
import com.arktall.core.document.DocumentService;
import com.arktall.core.document.DocumentTemplate;
import com.arktall.core.file.FileService;
import com.arktall.core.file.FileType;
import com.arktall.core.file.StoredFile;
import com.arktall.membership.contract.EmploymentType;
import com.arktall.membership.record.CpfValidator;
import com.arktall.membership.record.EmployeeRecord;
import com.arktall.membership.record.EmployeeRecordService;
import com.arktall.shared.authorization.CompanyContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Documentos da empresa gerados dos dados (A7; ADMISSAO-TECNICO §9 — "a parte mais valiosa"). Cada geração grava a
 * versão do modelo e os dados usados ({@code data_snapshot}); gerar de novo é correção: documento novo que substitui
 * o anterior (RI-19).
 */
@Service
public class AdmissionDocumentService {

    static final String EQUIPMENT_TERM = "EQUIPMENT_TERM";
    private static final DateTimeFormatter BR_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private final AdmissionAccess access;
    private final AdmissionService admissionService;
    private final AdmissionFileService fileService;
    private final AdmissionItemRepository itemRepository;
    private final AdmissionRequirementRepository requirementRepository;
    private final EmployeeRecordService recordService;
    private final CompanyService companyService;
    private final DepartmentService departmentService;
    private final DocumentService documentService;
    private final DocumentRenderer renderer;
    private final FileService files;
    private final AuditService auditService;

    public AdmissionDocumentService(AdmissionAccess access, AdmissionService admissionService,
                                    AdmissionFileService fileService, AdmissionItemRepository itemRepository,
                                    AdmissionRequirementRepository requirementRepository,
                                    EmployeeRecordService recordService, CompanyService companyService,
                                    DepartmentService departmentService, DocumentService documentService,
                                    DocumentRenderer renderer, FileService files, AuditService auditService) {
        this.access = access;
        this.admissionService = admissionService;
        this.fileService = fileService;
        this.itemRepository = itemRepository;
        this.requirementRepository = requirementRepository;
        this.recordService = recordService;
        this.companyService = companyService;
        this.departmentService = departmentService;
        this.documentService = documentService;
        this.renderer = renderer;
        this.files = files;
        this.auditService = auditService;
    }

    /**
     * Gera os documentos da admissão. Sem {@code itemIds}: todos os ainda não gerados (ou devolvidos). Com
     * {@code itemIds}: só esses — regerar é correção. O termo de equipamento só sai com a descrição do equipamento.
     */
    @Transactional
    public List<Document> generate(CompanyContext hr, UUID admissionId, Set<UUID> itemIds,
                                   String equipmentDescription) {
        Admission admission = access.forHr(hr, admissionId);
        if (!AdmissionStateMachine.canGenerate(admission.getStatus())) {
            throw new InvalidTransitionException("Não dá para gerar documentos nesta etapa da admissão.");
        }
        if (admission.getMembershipId() == null) {
            throw new AdmissionRuleException("O admitido ainda não aceitou o convite.");
        }
        EmployeeRecord record = recordService.snapshot(admission.getMembershipId()).record();
        if (record == null || record.getFullName() == null || record.getCpf() == null) {
            throw new AdmissionRuleException("O admitido ainda não preencheu \"Seus dados\".");
        }
        boolean explicit = itemIds != null && !itemIds.isEmpty();
        List<Document> generated = new ArrayList<>();
        for (ItemView view : admissionService.details(admission).items()) {
            AdmissionRequirement requirement = view.requirement();
            AdmissionItem item = view.item();
            if (requirement.getTemplateCode() == null || (explicit && !itemIds.contains(item.getId()))) {
                continue;
            }
            Optional<Document> current = fileService.latest(item.getId());
            if (!explicit && !needsGeneration(item, requirement, current)) {
                continue;
            }
            if (explicit && item.getStatus().isResolved()) {
                throw new AdmissionRuleException("\"" + requirement.getLabel()
                        + "\" já foi aprovado ou dispensado; devolva o item antes de gerar de novo.");
            }
            if (requirement.getTemplateCode().equals(EQUIPMENT_TERM)
                    && (equipmentDescription == null || equipmentDescription.isBlank())) {
                if (explicit) {
                    throw new AdmissionRuleException("Descreva o equipamento para gerar o termo.");
                }
                continue;
            }
            generated.add(generateOne(hr, admission, record, item, requirement, current, equipmentDescription));
        }
        return generated;
    }

    private boolean needsGeneration(AdmissionItem item, AdmissionRequirement requirement,
                                    Optional<Document> current) {
        if (current.isEmpty()) {
            return true;
        }
        // devolvido pelo RH: gerar de novo. Aceites já dados não são regerados sem pedido explícito.
        return item.getStatus() == ItemStatus.RETURNED && requirement.getKind() == RequirementKind.GENERATED_DOCUMENT;
    }

    private Document generateOne(CompanyContext hr, Admission admission, EmployeeRecord record, AdmissionItem item,
                                 AdmissionRequirement requirement, Optional<Document> current,
                                 String equipmentDescription) {
        DocumentTemplate template = documentService.activeTemplate(requirement.getTemplateCode());
        Map<String, Object> variables = variables(admission, record, equipmentDescription);
        byte[] pdf = renderer.renderPdf(template.getBody(), variables);
        String fileName = template.getName() + " - " + record.getFullName() + ".pdf";
        StoredFile file = files.storeGenerated(admission.getCompanyId(), hr.personId(), fileName, FileType.PDF, pdf);
        Document document = documentService.registerGenerated(admission.getCompanyId(), admission.getMembershipId(),
                template, variables, file, item.getId(), current.map(Document::getId).orElse(null), hr.personId());
        if (requirement.getKind() == RequirementKind.GENERATED_DOCUMENT) {
            item.submit(Instant.now());
            itemRepository.save(item);
        }
        auditService.record(admission.getCompanyId(), AdmissionService.actor(hr), AuditAction.GENERATE_DOCUMENT,
                AdmissionService.ENTITY, admission.getId(), Map.of("itemId", item.getId(),
                        "template", template.getCode(), "templateVersion", template.getVersion(),
                        "documentId", document.getId(), "supersedes", String.valueOf(current.map(Document::getId)
                                .orElse(null))));
        return document;
    }

    /** O {@code data_snapshot}: tudo o que o modelo pode usar, já formatado para leitura. */
    Map<String, Object> variables(Admission admission, EmployeeRecord r, String equipmentDescription) {
        Company company = companyService.findById(admission.getCompanyId());
        EmployeeRecordService.Snapshot snapshot = recordService.snapshot(admission.getMembershipId());
        Map<String, Object> employee = new LinkedHashMap<>();
        employee.put("fullName", r.getFullName());
        employee.put("socialName", r.getSocialName());
        employee.put("cpf", formatCpf(r.getCpf()));
        employee.put("pisNis", r.getPisNis());
        employee.put("birthDate", date(r.getBirthDate()));
        employee.put("nationality", r.getNationality());
        employee.put("birthplace", r.getBirthplace());
        employee.put("maritalStatus", label(r.getMaritalStatus()));
        employee.put("educationLevel", label(r.getEducationLevel()));
        employee.put("motherName", r.getMotherName());
        employee.put("address", Stream.of(r.getStreet(), r.getNumber(), r.getComplement(), r.getDistrict(),
                        r.getCity() == null ? null : r.getCity() + "/" + r.getState(),
                        r.getPostalCode() == null ? null : "CEP " + r.getPostalCode())
                .filter(part -> part != null && !part.isBlank()).collect(Collectors.joining(", ")));
        employee.put("phone", r.getPhone());
        employee.put("transportVoucher", r.getTransportVoucherOptIn() == null ? "não informado"
                : r.getTransportVoucherOptIn() ? "optou" : "não optou");
        employee.put("dependents", Boolean.TRUE.equals(r.getNoDependents()) ? "não possui"
                : snapshot.dependents().size() + " informado(s)");

        Map<String, Object> contract = new LinkedHashMap<>();
        contract.put("typeLabel", typeLabel(admission.getEmploymentType()));
        contract.put("jobTitle", admission.getJobTitle());
        contract.put("department", admission.getDepartmentId() == null ? null
                : departmentService.findInCompany(admission.getCompanyId(), admission.getDepartmentId()).getName());
        contract.put("startDate", date(admission.getStartDate()));
        contract.put("endDate", date(admission.getEndDate()));
        contract.put("salary", money(admission.getSalaryAmount()));
        contract.put("weeklyHours", admission.getWeeklyHours() == null ? null
                : admission.getWeeklyHours().stripTrailingZeros().toPlainString());
        contract.put("contractValue", money(admission.getContractValue()));

        Map<String, Object> variables = new LinkedHashMap<>();
        variables.put("today", date(LocalDate.now()));
        variables.put("company", Map.of("legalName", company.getLegalName(), "taxId", company.getTaxId()));
        variables.put("employee", employee);
        variables.put("contract", contract);
        variables.put("equipment", Map.of("description", equipmentDescription == null ? "" : equipmentDescription));
        return variables;
    }

    static String typeLabel(EmploymentType type) {
        return switch (type) {
            case CLT -> "CLT por prazo indeterminado";
            case CLT_TRIAL -> "CLT de experiência";
            case CLT_FIXED_TERM -> "CLT por prazo determinado";
            case APPRENTICE -> "aprendizagem";
            case INTERN -> "estágio";
            case TEMPORARY -> "trabalho temporário";
            case CONTRACTOR -> "prestação de serviços (PJ)";
        };
    }

    private static String label(String code) {
        if (code == null) {
            return null;
        }
        return switch (code) {
            case "SINGLE" -> "solteiro(a)";
            case "MARRIED" -> "casado(a)";
            case "STABLE_UNION" -> "união estável";
            case "DIVORCED" -> "divorciado(a)";
            case "SEPARATED" -> "separado(a)";
            case "WIDOWED" -> "viúvo(a)";
            case "HIGH_SCHOOL" -> "ensino médio completo";
            case "HIGHER" -> "superior completo";
            case "HIGHER_INCOMPLETE" -> "superior incompleto";
            case "POSTGRADUATE" -> "pós-graduação";
            default -> code.toLowerCase(Locale.ROOT).replace('_', ' ');
        };
    }

    private static String date(LocalDate date) {
        return date == null ? null : BR_DATE.format(date);
    }

    private static String money(BigDecimal value) {
        return value == null ? null : NumberFormat.getCurrencyInstance(PT_BR).format(value).replace(' ', ' ');
    }

    private static String formatCpf(String cpf) {
        String d = CpfValidator.normalize(cpf);
        return d == null || d.length() != 11 ? cpf
                : d.substring(0, 3) + "." + d.substring(3, 6) + "." + d.substring(6, 9) + "-" + d.substring(9);
    }
}
