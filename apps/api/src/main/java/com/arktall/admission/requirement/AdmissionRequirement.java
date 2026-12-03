package com.arktall.admission.requirement;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.util.UUID;

/** Item do catálogo de exigências (V18). Só leitura para o app na v1. */
@Entity
@Immutable
@Table(name = "admission_requirement")
public class AdmissionRequirement {

    @Id
    private UUID id;

    @Column(name = "company_id")
    private UUID companyId;

    @Column(nullable = false, length = 60)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RequirementSection section;

    @Column(nullable = false, length = 150)
    private String label;

    @Column(name = "help_text", nullable = false, length = 600)
    private String helpText;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RequirementKind kind;

    @Enumerated(EnumType.STRING)
    @Column(name = "form_code", length = 30)
    private FormCode formCode;

    @Column(name = "document_type_code", length = 40)
    private String documentTypeCode;

    @Column(name = "template_code", length = 60)
    private String templateCode;

    @Column(nullable = false)
    private boolean required;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false)
    private int version;

    protected AdmissionRequirement() {
    }

    public UUID getId() {
        return id;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public String getCode() {
        return code;
    }

    public RequirementSection getSection() {
        return section;
    }

    public String getLabel() {
        return label;
    }

    public String getHelpText() {
        return helpText;
    }

    public RequirementKind getKind() {
        return kind;
    }

    public FormCode getFormCode() {
        return formCode;
    }

    public String getDocumentTypeCode() {
        return documentTypeCode;
    }

    public String getTemplateCode() {
        return templateCode;
    }

    public boolean isRequired() {
        return required;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public boolean isActive() {
        return active;
    }

    public int getVersion() {
        return version;
    }
}
