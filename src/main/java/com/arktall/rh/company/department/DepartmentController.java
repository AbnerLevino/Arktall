package com.arktall.rh.company.department;

import com.arktall.rh.membership.membership.MembershipRole;
import com.arktall.rh.shared.authorization.CompanyContext;
import com.arktall.rh.shared.authorization.RequireRole;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/companies/{companyId}/departments")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @PostMapping
    public ResponseEntity<DepartmentResponse> create(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @Valid @RequestBody CreateDepartmentRequest request) {
        Department department = departmentService.create(context.companyId(), request.name(),
                request.parentDepartmentId());
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(department));
    }

    @GetMapping
    public ResponseEntity<List<DepartmentResponse>> list(CompanyContext context) {
        List<DepartmentResponse> departments = departmentService.listByCompany(context.companyId())
                .stream().map(this::toResponse).toList();
        return ResponseEntity.ok(departments);
    }

    @PatchMapping("/{departmentId}/name")
    public ResponseEntity<DepartmentResponse> rename(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID departmentId,
            @Valid @RequestBody RenameDepartmentRequest request) {
        Department department = departmentService.rename(context.companyId(), departmentId, request.name());
        return ResponseEntity.ok(toResponse(department));
    }

    @PatchMapping("/{departmentId}/parent")
    public ResponseEntity<DepartmentResponse> move(
            @RequireRole({MembershipRole.HR, MembershipRole.ADMIN}) CompanyContext context,
            @PathVariable UUID departmentId,
            @RequestBody MoveDepartmentRequest request) {
        Department department = departmentService.move(context.companyId(), departmentId,
                request.parentDepartmentId());
        return ResponseEntity.ok(toResponse(department));
    }

    private DepartmentResponse toResponse(Department department) {
        return new DepartmentResponse(department.getId(), department.getCompanyId(), department.getName(),
                department.getParentDepartmentId());
    }

    public record CreateDepartmentRequest(@NotBlank String name, UUID parentDepartmentId) {
    }

    public record RenameDepartmentRequest(@NotBlank String name) {
    }

    public record MoveDepartmentRequest(UUID parentDepartmentId) {
    }

    public record DepartmentResponse(UUID id, UUID companyId, String name, UUID parentDepartmentId) {
    }
}
