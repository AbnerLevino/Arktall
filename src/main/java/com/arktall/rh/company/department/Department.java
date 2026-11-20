package com.arktall.rh.company.department;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "department")
public class Department {

    @Id
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "parent_department_id")
    private UUID parentDepartmentId;

    protected Department() {
    }

    public Department(UUID id, UUID companyId, String name, UUID parentDepartmentId) {
        this.id = id;
        this.companyId = companyId;
        this.name = name;
        this.parentDepartmentId = parentDepartmentId;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public String getName() {
        return name;
    }

    public UUID getParentDepartmentId() {
        return parentDepartmentId;
    }

    public void rename(String newName) {
        this.name = newName;
    }

    public void moveTo(UUID newParentDepartmentId) {
        this.parentDepartmentId = newParentDepartmentId;
    }
}
