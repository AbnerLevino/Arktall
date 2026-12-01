package com.arktall.admission;

import com.arktall.admission.exception.AdmissionNotFoundException;
import com.arktall.company.department.DepartmentManager;
import com.arktall.company.department.DepartmentManagerRepository;
import com.arktall.membership.MembershipRole;
import com.arktall.shared.authorization.CompanyContext;
import com.arktall.shared.authorization.MemberContext;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Quem vê qual admissão (ADMISSAO-TECNICO §3; DEC-RH-69 item 1). O admitido é autorizado pela **posse** da admissão
 * ({@code admission.membership_id} = vínculo dele), nunca por papel — CANDIDATE não tem papel. HR/ADMIN veem todas;
 * MANAGER, só as dos departamentos que gerencia. Fora disso, 404 (não revela que existe).
 */
@Component
public class AdmissionAccess {

    private final AdmissionRepository admissionRepository;
    private final AdmissionItemRepository itemRepository;
    private final DepartmentManagerRepository departmentManagerRepository;

    public AdmissionAccess(AdmissionRepository admissionRepository, AdmissionItemRepository itemRepository,
                           DepartmentManagerRepository departmentManagerRepository) {
        this.admissionRepository = admissionRepository;
        this.itemRepository = itemRepository;
        this.departmentManagerRepository = departmentManagerRepository;
    }

    public static boolean isHr(CompanyContext context) {
        MembershipRole role = context.membership().getRole();
        return role == MembershipRole.HR || role == MembershipRole.ADMIN;
    }

    @Transactional(readOnly = true)
    public Admission forHr(CompanyContext context, UUID admissionId) {
        if (!isHr(context)) {
            throw new AdmissionNotFoundException();
        }
        return inCompany(context.companyId(), admissionId);
    }

    /** HR/ADMIN, ou MANAGER do departamento da admissão. */
    @Transactional(readOnly = true)
    public Admission forViewer(CompanyContext context, UUID admissionId) {
        Admission admission = inCompany(context.companyId(), admissionId);
        if (isHr(context) || managedDepartments(context).contains(admission.getDepartmentId())) {
            return admission;
        }
        throw new AdmissionNotFoundException();
    }

    @Transactional(readOnly = true)
    public List<Admission> visibleTo(CompanyContext context) {
        if (isHr(context)) {
            return admissionRepository.findByCompanyIdOrderByStartDateAsc(context.companyId());
        }
        Set<UUID> departments = managedDepartments(context);
        return departments.isEmpty() ? List.of()
                : admissionRepository.findByCompanyIdAndDepartmentIdInOrderByStartDateAsc(context.companyId(),
                departments);
    }

    /** A admissão do próprio admitido (a mais recente do vínculo dele). */
    @Transactional(readOnly = true)
    public Admission forAdmittee(MemberContext context) {
        return admissionRepository.findFirstByMembershipIdOrderByCreatedAtDesc(context.membership().getId())
                .filter(a -> a.getCompanyId().equals(context.companyId()))
                .orElseThrow(AdmissionNotFoundException::new);
    }

    @Transactional(readOnly = true)
    public AdmissionItem item(Admission admission, UUID itemId) {
        return itemRepository.findById(itemId)
                .filter(item -> item.getAdmissionId().equals(admission.getId()))
                .orElseThrow(AdmissionNotFoundException::new);
    }

    private Admission inCompany(UUID companyId, UUID admissionId) {
        return admissionRepository.findById(admissionId)
                .filter(a -> a.getCompanyId().equals(companyId))
                .orElseThrow(AdmissionNotFoundException::new);
    }

    private Set<UUID> managedDepartments(CompanyContext context) {
        if (context.membership().getRole() != MembershipRole.MANAGER) {
            return Set.of();
        }
        return departmentManagerRepository.findByMembershipIdAndUnassignedAtIsNull(context.membership().getId())
                .stream().map(DepartmentManager::getDepartmentId).collect(Collectors.toSet());
    }
}
