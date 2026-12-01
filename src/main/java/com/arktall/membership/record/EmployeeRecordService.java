package com.arktall.membership.record;

import com.arktall.membership.record.exception.InvalidRecordException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Ficha do colaborador (A5). Cada {@code save*} devolve os NOMES dos campos que mudaram — é o que vai para a
 * auditoria (§6.3: histórico pela audit_log), nunca os valores. Quem chama decide quem pode (admissão: o próprio
 * admitido, enquanto a admissão está com ele).
 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class EmployeeRecordService {

    private final EmployeeRecordRepository recordRepository;
    private final EmployeeSensitiveDataRepository sensitiveRepository;
    private final EmployeeBankAccountRepository bankRepository;
    private final EmployeeDependentRepository dependentRepository;

    public EmployeeRecordService(EmployeeRecordRepository recordRepository,
                                 EmployeeSensitiveDataRepository sensitiveRepository,
                                 EmployeeBankAccountRepository bankRepository,
                                 EmployeeDependentRepository dependentRepository) {
        this.recordRepository = recordRepository;
        this.sensitiveRepository = sensitiveRepository;
        this.bankRepository = bankRepository;
        this.dependentRepository = dependentRepository;
    }

    public List<String> savePersonal(UUID companyId, UUID membershipId, RecordForms.PersonalData form) {
        String cpf = CpfValidator.normalize(form.cpf());
        if (!CpfValidator.isValid(cpf)) {
            throw new InvalidRecordException("CPF inválido.");
        }
        EmployeeRecord r = record(companyId, membershipId);
        Changes c = new Changes();
        r.fullName = c.set("fullName", r.fullName, form.fullName().strip());
        r.socialName = c.set("socialName", r.socialName, blank(form.socialName()));
        r.birthDate = c.set("birthDate", r.birthDate, form.birthDate());
        r.cpf = c.set("cpf", r.cpf, cpf);
        r.nationality = c.set("nationality", r.nationality, blank(form.nationality()));
        r.birthplace = c.set("birthplace", r.birthplace, blank(form.birthplace()));
        r.maritalStatus = c.set("maritalStatus", r.maritalStatus, form.maritalStatus());
        r.educationLevel = c.set("educationLevel", r.educationLevel, form.educationLevel());
        r.motherName = c.set("motherName", r.motherName, blank(form.motherName()));
        r.pisNis = c.set("pisNis", r.pisNis, blank(form.pisNis()));
        r.postalCode = c.set("postalCode", r.postalCode, form.postalCode().replace("-", ""));
        r.street = c.set("street", r.street, form.street().strip());
        r.number = c.set("number", r.number, form.number().strip());
        r.complement = c.set("complement", r.complement, blank(form.complement()));
        r.district = c.set("district", r.district, form.district().strip());
        r.city = c.set("city", r.city, form.city().strip());
        r.state = c.set("state", r.state, form.state().toUpperCase(Locale.ROOT));
        r.phone = c.set("phone", r.phone, form.phone().strip());
        r.personalEmail = c.set("personalEmail", r.personalEmail, blank(form.personalEmail()));
        r.emergencyContactName = c.set("emergencyContactName", r.emergencyContactName,
                blank(form.emergencyContactName()));
        r.emergencyContactPhone = c.set("emergencyContactPhone", r.emergencyContactPhone,
                blank(form.emergencyContactPhone()));
        r.updatedAt = Instant.now();
        recordRepository.save(r);
        return c.fields;
    }

    public List<String> saveSensitive(UUID companyId, UUID membershipId, RecordForms.SensitiveData form) {
        if (Boolean.TRUE.equals(form.hasDisability()) && form.disabilityType() == null) {
            throw new InvalidRecordException("Informe o tipo de deficiência.");
        }
        EmployeeSensitiveData s = sensitiveRepository.findByMembershipId(membershipId)
                .orElseGet(() -> new EmployeeSensitiveData(companyId, membershipId, Instant.now()));
        Changes c = new Changes();
        s.raceColor = c.set("raceColor", s.raceColor, form.raceColor());
        s.hasDisability = c.set("hasDisability", s.hasDisability, form.hasDisability());
        s.disabilityType = c.set("disabilityType", s.disabilityType,
                Boolean.TRUE.equals(form.hasDisability()) ? form.disabilityType() : null);
        s.updatedAt = Instant.now();
        sensitiveRepository.save(s);
        return c.fields;
    }

    /** Durante a admissão, a conta em aberto é atualizada no lugar (ainda não há histórico oficial a preservar). */
    public List<String> saveBankAccount(UUID companyId, UUID membershipId, RecordForms.BankAccount form) {
        EmployeeBankAccount b = bankRepository.findByMembershipIdAndValidToIsNull(membershipId)
                .orElseGet(() -> new EmployeeBankAccount(companyId, membershipId, LocalDate.now()));
        Changes c = new Changes();
        b.bankCode = c.set("bankCode", b.bankCode, form.bankCode());
        b.branch = c.set("branch", b.branch, form.branch().strip());
        b.accountNumber = c.set("accountNumber", b.accountNumber, form.accountNumber().strip());
        b.accountType = c.set("accountType", b.accountType, form.accountType());
        b.pixKey = c.set("pixKey", b.pixKey, blank(form.pixKey()));
        bankRepository.save(b);
        return c.fields;
    }

    /** Substitui a lista de dependentes (durante a admissão). Ou confirma "não tenho", ou informa ao menos um. */
    public List<String> saveDependents(UUID companyId, UUID membershipId, RecordForms.Dependents form) {
        if (form.noDependents() == !form.dependents().isEmpty()) {
            throw new InvalidRecordException(form.noDependents()
                    ? "Você marcou que não tem dependentes, mas informou algum."
                    : "Informe os dependentes ou confirme que não tem.");
        }
        for (RecordForms.Dependent d : form.dependents()) {
            String cpf = CpfValidator.normalize(d.cpf());
            if (cpf != null && !CpfValidator.isValid(cpf)) {
                throw new InvalidRecordException("CPF inválido no dependente " + d.fullName() + ".");
            }
            if (d.forIncomeTax() && cpf == null) {
                throw new InvalidRecordException("O imposto de renda exige o CPF do dependente " + d.fullName() + ".");
            }
        }
        dependentRepository.deleteAll(dependentRepository.findByMembershipIdAndValidToIsNullOrderByBirthDateAsc(
                membershipId));
        for (RecordForms.Dependent d : form.dependents()) {
            EmployeeDependent e = new EmployeeDependent(companyId, membershipId, LocalDate.now());
            e.fullName = d.fullName().strip();
            e.birthDate = d.birthDate();
            e.cpf = CpfValidator.normalize(d.cpf());
            e.relationship = d.relationship();
            e.forIncomeTax = d.forIncomeTax();
            e.forFamilyAllowance = d.forFamilyAllowance();
            dependentRepository.save(e);
        }
        EmployeeRecord r = record(companyId, membershipId);
        r.noDependents = form.noDependents();
        r.updatedAt = Instant.now();
        recordRepository.save(r);
        return List.of("dependents", "noDependents");
    }

    public List<String> saveBenefits(UUID companyId, UUID membershipId, RecordForms.Benefits form) {
        EmployeeRecord r = record(companyId, membershipId);
        Changes c = new Changes();
        r.transportVoucherOptIn = c.set("transportVoucherOptIn", r.transportVoucherOptIn,
                form.transportVoucherOptIn());
        r.updatedAt = Instant.now();
        recordRepository.save(r);
        return c.fields;
    }

    @Transactional(propagation = Propagation.SUPPORTS, readOnly = true)
    public Snapshot snapshot(UUID membershipId) {
        return new Snapshot(recordRepository.findByMembershipId(membershipId).orElse(null),
                bankRepository.findByMembershipIdAndValidToIsNull(membershipId).orElse(null),
                dependentRepository.findByMembershipIdAndValidToIsNullOrderByBirthDateAsc(membershipId));
    }

    /** Dados sensíveis: quem chama audita a leitura (VIEW_SENSITIVE). */
    @Transactional(propagation = Propagation.SUPPORTS, readOnly = true)
    public Optional<EmployeeSensitiveData> sensitive(UUID membershipId) {
        return sensitiveRepository.findByMembershipId(membershipId);
    }

    private EmployeeRecord record(UUID companyId, UUID membershipId) {
        return recordRepository.findByMembershipId(membershipId)
                .orElseGet(() -> new EmployeeRecord(companyId, membershipId, Instant.now()));
    }

    private static String blank(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    /** Ficha (sem sensíveis), conta em aberto e dependentes em vigor. */
    public record Snapshot(EmployeeRecord record, EmployeeBankAccount bankAccount,
                           List<EmployeeDependent> dependents) {
    }

    private static final class Changes {
        final List<String> fields = new ArrayList<>();

        <T> T set(String field, T oldValue, T newValue) {
            if (!Objects.equals(oldValue, newValue)) {
                fields.add(field);
            }
            return newValue;
        }
    }
}
