package com.arktall.admission.web;

import com.arktall.admission.ContractCombos;
import com.arktall.admission.JourneyCalculator;
import com.arktall.admission.web.dto.ComboRequirementResponse;
import com.arktall.admission.web.dto.ComboResponse;
import com.arktall.admission.web.dto.UpdateComboRequest;
import com.arktall.membership.MembershipRole;
import com.arktall.membership.contract.EmploymentType;
import com.arktall.shared.authorization.CompanyContext;
import com.arktall.shared.authorization.RequireRole;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Combos de contrato da empresa (DEC-RH-100): ver o pacote de cada tipo e ajustar a política. */
@RestController
@RequestMapping("/api/companies/{companyId}/contract-combos")
public class ContractComboController {

    private final ContractCombos combos;

    public ContractComboController(ContractCombos combos) {
        this.combos = combos;
    }

    @GetMapping
    public ResponseEntity<List<ComboResponse>> list(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context) {
        return ResponseEntity.ok(combos.combos(context.companyId()).stream().map(ContractComboController::toResponse)
                .toList());
    }

    @PutMapping("/{employmentType}")
    public ResponseEntity<ComboResponse> update(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable EmploymentType employmentType, @Valid @RequestBody UpdateComboRequest request) {
        ContractCombos.Combo combo = combos.update(context, employmentType, new ContractCombos.Policy(
                request.enabled(), request.medicalExam(), request.signatures(), request.trialFirstDays(),
                request.trialSecondDays()));
        return ResponseEntity.ok(toResponse(combo));
    }

    static ComboResponse toResponse(ContractCombos.Combo combo) {
        return new ComboResponse(combo.employmentType(), combo.enabled(), combo.steps(),
                combo.requirements().stream().map(r -> new ComboRequirementResponse(r.getCode(), r.getLabel(),
                        r.getSection(), r.getKind(), r.isRequired(), JourneyCalculator.stepOf(r.getSection())))
                        .toList(),
                combo.trialFirstDays(), combo.trialSecondDays());
    }
}
