package com.arktall.company.position.web;

import com.arktall.company.position.JobPosition;
import com.arktall.company.position.JobPositionService;
import com.arktall.company.position.web.dto.CreateJobPositionRequest;
import com.arktall.company.position.web.dto.JobPositionResponse;
import com.arktall.membership.MembershipRole;
import com.arktall.shared.authorization.CompanyContext;
import com.arktall.shared.authorization.RequireRole;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Cargos da empresa para o dropdown da admissão (DEC-RH-100). */
@RestController
@RequestMapping("/api/companies/{companyId}/job-positions")
public class JobPositionController {

    private final JobPositionService service;

    public JobPositionController(JobPositionService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<JobPositionResponse>> list(CompanyContext context) {
        return ResponseEntity.ok(service.list(context.companyId()).stream().map(JobPositionController::toResponse)
                .toList());
    }

    @PostMapping
    public ResponseEntity<JobPositionResponse> create(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @Valid @RequestBody CreateJobPositionRequest request) {
        JobPosition position = service.create(context.companyId(), request.name(), request.family(),
                context.membership().getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(position));
    }

    private static JobPositionResponse toResponse(JobPosition p) {
        return new JobPositionResponse(p.getId(), p.getName(), p.getFamily());
    }
}
