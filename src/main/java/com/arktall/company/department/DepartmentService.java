package com.arktall.company.department;

import com.arktall.company.department.exception.DepartmentCycleException;
import com.arktall.company.department.exception.DepartmentNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class DepartmentService {

    private final DepartmentRepository departmentRepository;

    public DepartmentService(DepartmentRepository departmentRepository) {
        this.departmentRepository = departmentRepository;
    }

    public Department create(UUID companyId, String name, UUID parentDepartmentId) {
        if (parentDepartmentId != null) {
            requireSameCompany(companyId, parentDepartmentId);
        }
        Department department = new Department(UUID.randomUUID(), companyId, name, parentDepartmentId);
        return departmentRepository.save(department);
    }

    public Department rename(UUID companyId, UUID departmentId, String newName) {
        Department department = findInCompany(companyId, departmentId);
        department.rename(newName);
        return departmentRepository.save(department);
    }

    public Department move(UUID companyId, UUID departmentId, UUID newParentDepartmentId) {
        Department department = findInCompany(companyId, departmentId);
        if (newParentDepartmentId != null) {
            requireSameCompany(companyId, newParentDepartmentId);
            // RA-15: nenhum ancestral do novo pai pode ser o próprio departamento (nem o novo pai ser ele mesmo).
            rejectIfCycle(departmentId, newParentDepartmentId);
        }
        department.moveTo(newParentDepartmentId);
        return departmentRepository.save(department);
    }

    public Department findById(UUID departmentId) {
        return departmentRepository.findById(departmentId)
                .orElseThrow(() -> new DepartmentNotFoundException(departmentId));
    }

    /**
     * Mesma busca de {@link #findById}, mas também confirma que o departamento é da empresa informada — evita
     * que alguém autorizado numa empresa manipule um departamento de outra só por adivinhar/saber o UUID.
     */
    public Department findInCompany(UUID companyId, UUID departmentId) {
        Department department = findById(departmentId);
        if (!department.getCompanyId().equals(companyId)) {
            throw new DepartmentNotFoundException(departmentId);
        }
        return department;
    }

    public List<Department> listByCompany(UUID companyId) {
        return departmentRepository.findByCompanyId(companyId);
    }

    private void requireSameCompany(UUID companyId, UUID otherDepartmentId) {
        Department other = findById(otherDepartmentId);
        if (!other.getCompanyId().equals(companyId)) {
            throw new DepartmentNotFoundException(otherDepartmentId);
        }
    }

    private void rejectIfCycle(UUID departmentId, UUID newParentDepartmentId) {
        UUID currentId = newParentDepartmentId;
        while (currentId != null) {
            if (currentId.equals(departmentId)) {
                throw new DepartmentCycleException(departmentId);
            }
            currentId = departmentRepository.findById(currentId)
                    .map(Department::getParentDepartmentId)
                    .orElse(null);
        }
    }
}
