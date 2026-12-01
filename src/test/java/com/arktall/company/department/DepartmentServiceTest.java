package com.arktall.company.department;

import com.arktall.company.department.exception.DepartmentCycleException;
import com.arktall.company.department.exception.DepartmentNotFoundException;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DepartmentServiceTest {

    private final DepartmentRepository departmentRepository = mock(DepartmentRepository.class);
    private final DepartmentService departmentService = new DepartmentService(departmentRepository);

    @Test
    void createsRootDepartment() {
        UUID companyId = UUID.randomUUID();
        when(departmentRepository.save(any(Department.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Department department = departmentService.create(companyId, "Engenharia", null);

        assertThat(department.getCompanyId()).isEqualTo(companyId);
        assertThat(department.getParentDepartmentId()).isNull();
    }

    @Test
    void rejectsParentFromAnotherCompany() {
        UUID companyId = UUID.randomUUID();
        UUID parentId = UUID.randomUUID();
        Department parentFromOtherCompany = new Department(parentId, UUID.randomUUID(), "Outra", null);
        when(departmentRepository.findById(parentId)).thenReturn(Optional.of(parentFromOtherCompany));

        assertThatThrownBy(() -> departmentService.create(companyId, "Filho", parentId))
                .isInstanceOf(DepartmentNotFoundException.class);
    }

    @Test
    void rejectsMovingDepartmentUnderItself() {
        UUID companyId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        Department department = new Department(departmentId, companyId, "Engenharia", null);
        when(departmentRepository.findById(departmentId)).thenReturn(Optional.of(department));

        assertThatThrownBy(() -> departmentService.move(companyId, departmentId, departmentId))
                .isInstanceOf(DepartmentCycleException.class);
    }

    @Test
    void rejectsMovingDepartmentUnderItsOwnDescendant() {
        UUID companyId = UUID.randomUUID();
        UUID grandparentId = UUID.randomUUID();
        UUID parentId = UUID.randomUUID();
        UUID childId = UUID.randomUUID();

        Department grandparent = new Department(grandparentId, companyId, "Diretoria", null);
        Department parent = new Department(parentId, companyId, "Engenharia", grandparentId);
        Department child = new Department(childId, companyId, "Backend", parentId);

        when(departmentRepository.findById(grandparentId)).thenReturn(Optional.of(grandparent));
        when(departmentRepository.findById(parentId)).thenReturn(Optional.of(parent));
        when(departmentRepository.findById(childId)).thenReturn(Optional.of(child));

        // tentar tornar "Diretoria" (grandparent) filha de "Backend" (sua própria neta) deve ser rejeitado.
        assertThatThrownBy(() -> departmentService.move(companyId, grandparentId, childId))
                .isInstanceOf(DepartmentCycleException.class);
    }

    @Test
    void allowsMovingDepartmentToUnrelatedParent() {
        UUID companyId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        UUID newParentId = UUID.randomUUID();

        Department department = new Department(departmentId, companyId, "Engenharia", null);
        Department newParent = new Department(newParentId, companyId, "Diretoria", null);

        when(departmentRepository.findById(departmentId)).thenReturn(Optional.of(department));
        when(departmentRepository.findById(newParentId)).thenReturn(Optional.of(newParent));
        when(departmentRepository.save(any(Department.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Department moved = departmentService.move(companyId, departmentId, newParentId);

        assertThat(moved.getParentDepartmentId()).isEqualTo(newParentId);
    }

    @Test
    void rejectsMovingDepartmentFromAnotherCompany() {
        UUID companyId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        Department departmentFromOtherCompany = new Department(departmentId, UUID.randomUUID(), "Outra", null);
        when(departmentRepository.findById(departmentId)).thenReturn(Optional.of(departmentFromOtherCompany));

        assertThatThrownBy(() -> departmentService.move(companyId, departmentId, null))
                .isInstanceOf(DepartmentNotFoundException.class);
    }

    @Test
    void rejectsRenamingDepartmentFromAnotherCompany() {
        UUID companyId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        Department departmentFromOtherCompany = new Department(departmentId, UUID.randomUUID(), "Outra", null);
        when(departmentRepository.findById(departmentId)).thenReturn(Optional.of(departmentFromOtherCompany));

        assertThatThrownBy(() -> departmentService.rename(companyId, departmentId, "Nova"))
                .isInstanceOf(DepartmentNotFoundException.class);
    }
}
