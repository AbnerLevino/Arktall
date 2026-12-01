package com.arktall.membership.contract;

import com.arktall.membership.EndReason;
import com.arktall.membership.contract.exception.ContractNotFoundException;
import com.arktall.membership.contract.exception.InvalidContractException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Vigências de contrato (DEC-RH-53, v2 §8, RA-14). Só é chamado de dentro de uma transação de quem coordena a
 * operação (o {@code MembershipService}), por isso {@code MANDATORY}: contrato nunca nasce ou fecha sozinho, sem o
 * vínculo e o evento que vão junto.
 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class ContractService {

    private final EmploymentContractRepository repository;

    public ContractService(EmploymentContractRepository repository) {
        this.repository = repository;
    }

    public EmploymentContract open(UUID companyId, UUID membershipId, ContractTerms terms, LocalDate validFrom,
                                   UUID createdByMembershipId) {
        validate(terms, validFrom);
        repository.findByMembershipIdAndValidToIsNull(membershipId).ifPresent(current -> {
            throw new InvalidContractException("Essa pessoa já tem um contrato em vigor; use a troca de contrato.");
        });
        return repository.save(new EmploymentContract(UUID.randomUUID(), companyId, membershipId, terms, validFrom,
                createdByMembershipId, Instant.now()));
    }

    /**
     * Troca de contrato (RA-14): fecha a vigência atual na véspera de {@code effectiveDate} com
     * {@link EndReason#CONTRACT_CHANGE} e abre a nova no mesmo vínculo.
     */
    public EmploymentContract change(UUID companyId, UUID membershipId, ContractTerms terms, LocalDate effectiveDate,
                                     UUID createdByMembershipId) {
        validate(terms, effectiveDate);
        EmploymentContract current = current(membershipId);
        if (!effectiveDate.isAfter(current.getValidFrom())) {
            throw new InvalidContractException(
                    "A troca de contrato precisa começar depois do início do contrato atual.");
        }
        current.close(effectiveDate.minusDays(1), EndReason.CONTRACT_CHANGE);
        repository.saveAndFlush(current);
        return repository.save(new EmploymentContract(UUID.randomUUID(), companyId, membershipId, terms,
                effectiveDate, createdByMembershipId, Instant.now()));
    }

    /** Fecha o contrato em vigor com o motivo do término, conferindo a matriz motivo × tipo. */
    public EmploymentContract close(UUID membershipId, LocalDate endDate, EndReason reason) {
        if (reason == EndReason.CONTRACT_CHANGE) {
            throw new InvalidContractException("Troca de contrato não encerra o vínculo; use a troca de contrato.");
        }
        EmploymentContract current = current(membershipId);
        if (!current.getEmploymentType().allows(reason)) {
            throw new InvalidContractException("Esse motivo de término não vale para esse tipo de contrato.");
        }
        if (endDate.isBefore(current.getValidFrom())) {
            throw new InvalidContractException("O término não pode ser antes do início do contrato.");
        }
        current.close(endDate, reason);
        return repository.save(current);
    }

    @Transactional(propagation = Propagation.SUPPORTS, readOnly = true)
    public Optional<EmploymentContract> findCurrent(UUID membershipId) {
        return repository.findByMembershipIdAndValidToIsNull(membershipId);
    }

    @Transactional(propagation = Propagation.SUPPORTS, readOnly = true)
    public List<EmploymentContract> history(UUID membershipId) {
        return repository.findByMembershipIdOrderByValidFromAsc(membershipId);
    }

    private EmploymentContract current(UUID membershipId) {
        return repository.findByMembershipIdAndValidToIsNull(membershipId)
                .orElseThrow(() -> new ContractNotFoundException(membershipId));
    }

    /** Mesmas regras dos CHECKs da V10, com mensagem clara antes de chegar ao banco. */
    public static void validate(ContractTerms terms, LocalDate validFrom) {
        if (terms == null || terms.employmentType() == null) {
            throw new InvalidContractException("Informe o tipo de contrato.");
        }
        EmploymentType type = terms.employmentType();
        if (type.requiresPlannedEndDate() && terms.plannedEndDate() == null) {
            throw new InvalidContractException("Esse tipo de contrato exige a data de fim combinada.");
        }
        if (terms.plannedEndDate() != null && validFrom != null && terms.plannedEndDate().isBefore(validFrom)) {
            throw new InvalidContractException("A data de fim combinada não pode ser antes do início.");
        }
        if (type == EmploymentType.CONTRACTOR && terms.salaryAmount() != null) {
            throw new InvalidContractException("Contrato PJ não tem salário; informe o valor do contrato.");
        }
        if (type != EmploymentType.CONTRACTOR && terms.contractValue() != null) {
            throw new InvalidContractException("Valor de contrato de prestação só existe no PJ.");
        }
        if (terms.salaryAmount() != null && terms.salaryAmount().signum() < 0
                || terms.contractValue() != null && terms.contractValue().signum() < 0) {
            throw new InvalidContractException("Valores não podem ser negativos.");
        }
        if (terms.weeklyHours() != null && terms.weeklyHours().signum() <= 0) {
            throw new InvalidContractException("A jornada semanal precisa ser maior que zero.");
        }
    }
}
