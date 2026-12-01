package com.arktall.admission;

import com.arktall.admission.exception.AdmissionRuleException;
import com.arktall.admission.exception.FormValidationException;
import com.arktall.admission.exception.InvalidTransitionException;
import com.arktall.admission.requirement.AdmissionRequirement;
import com.arktall.admission.requirement.AdmissionRequirementRepository;
import com.arktall.admission.requirement.FormCode;
import com.arktall.admission.requirement.RequirementKind;
import com.arktall.core.audit.AuditAction;
import com.arktall.core.audit.AuditService;
import com.arktall.membership.record.EmployeeRecordService;
import com.arktall.membership.record.EmployeeSensitiveData;
import com.arktall.membership.record.RecordForms;
import com.arktall.shared.authorization.CompanyContext;
import com.arktall.shared.authorization.MemberContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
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
 * Formulários da admissão sobre a ficha do colaborador (A5). O admitido salva por item (salvamento automático por
 * seção na tela); cada salvamento válido marca o item como enviado. O RH lê a ficha com CPF e conta mascarados; os
 * dados completos e os sensíveis só por leitura auditada (VIEW_SENSITIVE). O gestor nunca lê a ficha.
 */
@Service
public class AdmissionFormService {

    private final AdmissionAccess access;
    private final AdmissionItemRepository itemRepository;
    private final AdmissionRequirementRepository requirementRepository;
    private final EmployeeRecordService recordService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    public AdmissionFormService(AdmissionAccess access, AdmissionItemRepository itemRepository,
                                AdmissionRequirementRepository requirementRepository,
                                EmployeeRecordService recordService, AuditService auditService,
                                ObjectMapper objectMapper, Validator validator) {
        this.access = access;
        this.itemRepository = itemRepository;
        this.requirementRepository = requirementRepository;
        this.recordService = recordService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    @Transactional
    public AdmissionItem saveForm(MemberContext admittee, UUID itemId, JsonNode body) {
        Admission admission = editableBy(admittee);
        AdmissionItem item = access.item(admission, itemId);
        AdmissionRequirement requirement = requirementRepository.findById(item.getRequirementId()).orElseThrow();
        if (requirement.getKind() != RequirementKind.FORM_SECTION) {
            throw new AdmissionRuleException("Esse item não é um formulário.");
        }
        UUID companyId = admission.getCompanyId();
        UUID membershipId = admission.getMembershipId();
        FormCode form = requirement.getFormCode();
        List<String> changed = switch (form) {
            case PERSONAL_DATA -> recordService.savePersonal(companyId, membershipId,
                    read(body, RecordForms.PersonalData.class));
            case SENSITIVE_DATA -> recordService.saveSensitive(companyId, membershipId,
                    read(body, RecordForms.SensitiveData.class));
            case BANK_ACCOUNT -> recordService.saveBankAccount(companyId, membershipId,
                    read(body, RecordForms.BankAccount.class));
            case DEPENDENTS -> recordService.saveDependents(companyId, membershipId,
                    read(body, RecordForms.Dependents.class));
            case BENEFITS -> recordService.saveBenefits(companyId, membershipId,
                    read(body, RecordForms.Benefits.class));
        };
        item.submit(Instant.now());
        itemRepository.save(item);
        auditService.record(companyId, AdmissionService.actor(admittee), AuditAction.UPDATE_RECORD,
                AdmissionService.ENTITY, admission.getId(),
                Map.of("itemId", item.getId(), "form", form, "fields", String.join(",", changed)));
        return item;
    }

    /** O próprio admitido lê a ficha dele (pré-preenchimento dos formulários), inclusive os sensíveis dele. */
    @Transactional(readOnly = true)
    public RecordView ownRecord(MemberContext admittee) {
        Admission admission = access.forAdmittee(admittee);
        return RecordView.full(recordService.snapshot(admission.getMembershipId()),
                recordService.sensitive(admission.getMembershipId()));
    }

    /** RH: ficha com CPF, conta e chave Pix mascarados; sem sensíveis. Não é auditada (não revela dado completo). */
    @Transactional(readOnly = true)
    public RecordView recordForHr(CompanyContext hr, UUID admissionId) {
        Admission admission = access.forHr(hr, admissionId);
        if (admission.getMembershipId() == null) {
            return RecordView.empty();
        }
        return RecordView.masked(recordService.snapshot(admission.getMembershipId()));
    }

    /** RH: ficha completa com sensíveis — toda leitura vira auditoria (VIEW_SENSITIVE). */
    @Transactional
    public RecordView sensitiveForHr(CompanyContext hr, UUID admissionId) {
        Admission admission = access.forHr(hr, admissionId);
        if (admission.getMembershipId() == null) {
            return RecordView.empty();
        }
        Optional<EmployeeSensitiveData> sensitive = recordService.sensitive(admission.getMembershipId());
        auditService.record(hr.companyId(), AdmissionService.actor(hr), AuditAction.VIEW_SENSITIVE,
                AdmissionService.ENTITY, admission.getId(), Map.of("scope", "record+sensitive"));
        return RecordView.full(recordService.snapshot(admission.getMembershipId()), sensitive);
    }

    Admission editableBy(MemberContext admittee) {
        Admission admission = access.forAdmittee(admittee);
        if (!AdmissionStateMachine.admitteeCanEdit(admission.getStatus())) {
            throw new InvalidTransitionException(admission.getStatus().isTerminal()
                    ? "Essa admissão foi encerrada."
                    : "O RH está revisando seus documentos. Se algo precisar de ajuste, ele devolve o item.");
        }
        return admission;
    }

    private <T> T read(JsonNode body, Class<T> type) {
        T form;
        try {
            form = objectMapper.treeToValue(body, type);
        } catch (Exception ex) {
            throw new FormValidationException("Não foi possível ler o formulário. Confira os campos.");
        }
        Set<ConstraintViolation<T>> violations = validator.validate(form);
        if (!violations.isEmpty()) {
            throw new FormValidationException("Confira: " + violations.stream()
                    .map(v -> v.getPropertyPath().toString()).sorted().distinct()
                    .collect(Collectors.joining(", ")) + ".");
        }
        return form;
    }
}
