package com.arktall.admission;

import com.arktall.admission.Journey.StepCode;
import com.arktall.admission.exception.AdmissionRuleException;
import com.arktall.admission.requirement.AdmissionRequirement;
import com.arktall.admission.requirement.RequirementCatalog;
import com.arktall.core.audit.AuditAction;
import com.arktall.core.audit.AuditService;
import com.arktall.membership.contract.EmploymentType;
import com.arktall.shared.authorization.CompanyContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Combos de contrato (DEC-RH-100): o pacote pronto de cada tipo de contrato — etapas, itens pedidos, prazos —
 * montado das regras da plataforma ({@code contract_step_rule}) e do catálogo, com a política da empresa por cima
 * ({@code company_contract_setting}). O que a lei fixa (REQUIRED) a empresa não desliga.
 */
@Service
public class ContractCombos {

    static final int DEFAULT_TRIAL_FIRST_DAYS = 45;
    static final int DEFAULT_TRIAL_SECOND_DAYS = 45;
    static final String ENTITY = "CONTRACT_COMBO";

    private final ContractStepRuleRepository ruleRepository;
    private final CompanyContractSettingRepository settingRepository;
    private final RequirementCatalog catalog;
    private final AuditService auditService;

    public ContractCombos(ContractStepRuleRepository ruleRepository,
                          CompanyContractSettingRepository settingRepository, RequirementCatalog catalog,
                          AuditService auditService) {
        this.ruleRepository = ruleRepository;
        this.settingRepository = settingRepository;
        this.catalog = catalog;
        this.auditService = auditService;
    }

    /** Uma etapa do combo: se vale, se a empresa pode desligar, o evento e o prazo da lei. */
    public record ComboStep(StepCode code, StepMode mode, boolean active, String esocialEvent,
                            Integer dueDaysBeforeStart, String legalBasis) {
    }

    /** O combo de um tipo de contrato para uma empresa. Experiência só no CLT_TRIAL. */
    public record Combo(EmploymentType employmentType, boolean enabled, List<ComboStep> steps,
                        List<AdmissionRequirement> requirements, Integer trialFirstDays, Integer trialSecondDays) {
    }

    /** O que o cálculo do caminho precisa saber das regras (as etapas de item vêm dos próprios itens). */
    public record StepRules(boolean proposal, String registrationEvent, Integer registrationDueDaysBefore) {
    }

    /** Pedido de mudança da política (nulos = padrão do combo). */
    public record Policy(boolean enabled, Boolean medicalExam, Boolean signatures, Integer trialFirstDays,
                         Integer trialSecondDays) {
    }

    @Transactional(readOnly = true)
    public List<Combo> combos(UUID companyId) {
        Map<EmploymentType, CompanyContractSetting> settings = settingsOf(companyId);
        Map<EmploymentType, Map<StepCode, ContractStepRule>> rules = currentRules();
        return Arrays.stream(EmploymentType.values())
                .map(type -> combo(type, rules.getOrDefault(type, Map.of()), settings.get(type)))
                .toList();
    }

    @Transactional(readOnly = true)
    public Combo combo(UUID companyId, EmploymentType type) {
        return combo(type, currentRules().getOrDefault(type, Map.of()), settingsOf(companyId).get(type));
    }

    /** Etapas ativas do tipo para a empresa: decidem quais itens do catálogo a admissão recebe. */
    @Transactional(readOnly = true)
    public Set<StepCode> activeSteps(UUID companyId, EmploymentType type) {
        return combo(companyId, type).steps().stream().filter(ComboStep::active).map(ComboStep::code)
                .collect(Collectors.toSet());
    }

    @Transactional(readOnly = true)
    public StepRules stepRules(EmploymentType type) {
        Map<StepCode, ContractStepRule> rules = currentRules().getOrDefault(type, Map.of());
        ContractStepRule registration = rules.get(StepCode.REGISTRATION);
        return new StepRules(rules.containsKey(StepCode.PROPOSAL),
                registration == null ? null : registration.getEsocialEvent(),
                registration == null ? null : registration.getDueDaysBeforeStart());
    }

    @Transactional
    public Combo update(CompanyContext hr, EmploymentType type, Policy policy) {
        UUID companyId = hr.companyId();
        Map<StepCode, ContractStepRule> rules = currentRules().getOrDefault(type, Map.of());
        requireOptional(rules, StepCode.MEDICAL_EXAM, policy.medicalExam(), "o exame admissional");
        requireOptional(rules, StepCode.SIGNATURES, policy.signatures(), "as assinaturas");
        boolean trial = type == EmploymentType.CLT_TRIAL;
        if (!trial && (policy.trialFirstDays() != null || policy.trialSecondDays() != null)) {
            throw new AdmissionRuleException("Os prazos de experiência só valem para o contrato de experiência.");
        }
        if (trial && policy.trialFirstDays() != null) {
            int second = policy.trialSecondDays() == null ? 0 : policy.trialSecondDays();
            if (policy.trialFirstDays() < 1 || second < 0 || policy.trialFirstDays() + second > 90) {
                throw new AdmissionRuleException(
                        "A experiência tem no máximo 90 dias, somando o primeiro período e a prorrogação.");
            }
        }
        if (!policy.enabled()) {
            boolean anotherEnabled = combos(companyId).stream()
                    .anyMatch(c -> c.employmentType() != type && c.enabled());
            if (!anotherEnabled) {
                throw new AdmissionRuleException("A empresa precisa usar ao menos um tipo de contrato.");
            }
        }
        CompanyContractSetting setting = settingRepository
                .findById(new CompanyContractSetting.Key(companyId, type))
                .orElseGet(() -> new CompanyContractSetting(companyId, type));
        setting.update(policy.enabled(), policy.medicalExam(), policy.signatures(), policy.trialFirstDays(),
                policy.trialSecondDays(), hr.membership().getId(), Instant.now());
        settingRepository.save(setting);
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("employmentType", type.name());
        details.put("enabled", policy.enabled());
        details.put("medicalExam", String.valueOf(policy.medicalExam()));
        details.put("signatures", String.valueOf(policy.signatures()));
        details.put("trialFirstDays", String.valueOf(policy.trialFirstDays()));
        details.put("trialSecondDays", String.valueOf(policy.trialSecondDays()));
        auditService.record(companyId, AdmissionService.actor(hr), AuditAction.UPDATE_SETTINGS, ENTITY, companyId,
                details);
        return combo(type, rules, setting);
    }

    private static void requireOptional(Map<StepCode, ContractStepRule> rules, StepCode code, Boolean value,
                                        String what) {
        if (value == null) {
            return;
        }
        ContractStepRule rule = rules.get(code);
        if (rule == null || rule.getMode() != StepMode.OPTIONAL) {
            throw new AdmissionRuleException("Neste tipo de contrato a empresa não decide " + what + ": "
                    + (rule == null ? "a etapa não existe." : "a lei ou o contrato exigem."));
        }
    }

    private Combo combo(EmploymentType type, Map<StepCode, ContractStepRule> rules, CompanyContractSetting setting) {
        List<ComboStep> steps = rules.values().stream()
                .sorted(Comparator.comparing(ContractStepRule::getStepCode))
                .map(r -> new ComboStep(r.getStepCode(), r.getMode(), isActive(r, setting), r.getEsocialEvent(),
                        r.getDueDaysBeforeStart(), r.getLegalBasis()))
                .toList();
        Set<StepCode> active = steps.stream().filter(ComboStep::active).map(ComboStep::code)
                .collect(Collectors.toSet());
        List<AdmissionRequirement> requirements = catalog.forEmploymentType(type).stream()
                .filter(r -> active.contains(JourneyCalculator.stepOf(r.getSection())))
                .toList();
        boolean trial = type == EmploymentType.CLT_TRIAL;
        Integer first = trial ? valueOr(setting == null ? null : setting.getTrialFirstDays(), DEFAULT_TRIAL_FIRST_DAYS)
                : null;
        Integer second = trial ? (setting != null && setting.getTrialFirstDays() != null
                ? valueOr(setting.getTrialSecondDays(), 0) : DEFAULT_TRIAL_SECOND_DAYS) : null;
        return new Combo(type, setting == null || setting.isEnabled(), steps, requirements, first, second);
    }

    private static boolean isActive(ContractStepRule rule, CompanyContractSetting setting) {
        if (rule.getMode() == StepMode.REQUIRED) {
            return true;
        }
        Boolean chosen = setting == null ? null : switch (rule.getStepCode()) {
            case MEDICAL_EXAM -> setting.getMedicalExam();
            case SIGNATURES -> setting.getSignatures();
            default -> null;
        };
        return chosen == null ? rule.isDefaultOn() : chosen;
    }

    private static Integer valueOr(Integer value, int fallback) {
        return value == null ? fallback : value;
    }

    private Map<EmploymentType, CompanyContractSetting> settingsOf(UUID companyId) {
        Map<EmploymentType, CompanyContractSetting> map = new EnumMap<>(EmploymentType.class);
        settingRepository.findByCompanyId(companyId).forEach(s -> map.put(s.getEmploymentType(), s));
        return map;
    }

    /** A regra vigente hoje de cada (tipo, etapa): a de maior valid_from que já começou. */
    private Map<EmploymentType, Map<StepCode, ContractStepRule>> currentRules() {
        LocalDate today = LocalDate.now();
        Map<EmploymentType, Map<StepCode, ContractStepRule>> map = new EnumMap<>(EmploymentType.class);
        for (ContractStepRule rule : ruleRepository.findAll()) {
            if (rule.getValidFrom().isAfter(today)) {
                continue;
            }
            Map<StepCode, ContractStepRule> byStep = map.computeIfAbsent(rule.getEmploymentType(),
                    t -> new EnumMap<>(StepCode.class));
            ContractStepRule existing = byStep.get(rule.getStepCode());
            if (existing == null || rule.getValidFrom().isAfter(existing.getValidFrom())) {
                byStep.put(rule.getStepCode(), rule);
            }
        }
        return map;
    }
}
