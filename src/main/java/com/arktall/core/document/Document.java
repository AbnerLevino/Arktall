package com.arktall.core.document;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

/**
 * Documento imutável (V17, RI-19). O conteúdo nunca muda; só retenção, guarda legal e descarte. Correção = documento
 * novo apontando o anterior em {@code supersedesDocumentId}.
 */
@Entity
@Table(name = "document")
public class Document {

    @Id
    private UUID id;

    @Column(name = "company_id", nullable = false, updatable = false)
    private UUID companyId;

    @Column(name = "membership_id", nullable = false, updatable = false)
    private UUID membershipId;

    @Column(name = "document_type_code", nullable = false, length = 40, updatable = false)
    private String documentTypeCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private DocumentOrigin origin;

    @Column(name = "file_id", nullable = false, updatable = false)
    private UUID fileId;

    @Column(name = "template_id", updatable = false)
    private UUID templateId;

    @Column(name = "template_version", updatable = false)
    private Integer templateVersion;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "data_snapshot", columnDefinition = "jsonb", updatable = false)
    private Map<String, Object> dataSnapshot;

    @Column(name = "supersedes_document_id", updatable = false)
    private UUID supersedesDocumentId;

    @Column(name = "admission_item_id", updatable = false)
    private UUID admissionItemId;

    @Column(name = "document_date", nullable = false, updatable = false)
    private LocalDate documentDate;

    @Column(name = "retention_policy_id", nullable = false)
    private UUID retentionPolicyId;

    @Column(name = "retention_basis_date")
    private LocalDate retentionBasisDate;

    @Column(name = "retain_until")
    private LocalDate retainUntil;

    @Column(name = "legal_hold", nullable = false)
    private boolean legalHold;

    @Column(name = "disposal_eligible_at")
    private Instant disposalEligibleAt;

    @Column(name = "disposed_at")
    private Instant disposedAt;

    @Column(name = "disposed_by_membership_id")
    private UUID disposedByMembershipId;

    @Column(name = "created_by_person_id", updatable = false)
    private UUID createdByPersonId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Document() {
    }

    Document(UUID id, UUID companyId, UUID membershipId, String documentTypeCode, DocumentOrigin origin, UUID fileId,
             DocumentTemplate template, Map<String, Object> dataSnapshot, UUID supersedesDocumentId,
             UUID admissionItemId, LocalDate documentDate, RetentionPolicy policy, UUID createdByPersonId,
             Instant createdAt) {
        this.id = id;
        this.companyId = companyId;
        this.membershipId = membershipId;
        this.documentTypeCode = documentTypeCode;
        this.origin = origin;
        this.fileId = fileId;
        this.templateId = template == null ? null : template.getId();
        this.templateVersion = template == null ? null : template.getVersion();
        this.dataSnapshot = dataSnapshot;
        this.supersedesDocumentId = supersedesDocumentId;
        this.admissionItemId = admissionItemId;
        this.documentDate = documentDate;
        this.retentionPolicyId = policy.getId();
        this.createdByPersonId = createdByPersonId;
        this.createdAt = createdAt;
    }

    void applyRetention(RetentionPolicy policy, LocalDate basisDate, LocalDate retainUntil) {
        this.retentionPolicyId = policy.getId();
        this.retentionBasisDate = basisDate;
        this.retainUntil = retainUntil;
    }

    void setLegalHold(boolean legalHold) {
        this.legalHold = legalHold;
        if (legalHold) {
            this.disposalEligibleAt = null;
        }
    }

    void markDisposalEligible(Instant now) {
        this.disposalEligibleAt = now;
    }

    void markDisposed(UUID byMembershipId, Instant now) {
        this.disposedAt = now;
        this.disposedByMembershipId = byMembershipId;
    }

    public boolean isDisposed() {
        return disposedAt != null;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public UUID getMembershipId() {
        return membershipId;
    }

    public String getDocumentTypeCode() {
        return documentTypeCode;
    }

    public DocumentOrigin getOrigin() {
        return origin;
    }

    public UUID getFileId() {
        return fileId;
    }

    public UUID getTemplateId() {
        return templateId;
    }

    public Integer getTemplateVersion() {
        return templateVersion;
    }

    public Map<String, Object> getDataSnapshot() {
        return dataSnapshot;
    }

    public UUID getSupersedesDocumentId() {
        return supersedesDocumentId;
    }

    public UUID getAdmissionItemId() {
        return admissionItemId;
    }

    public LocalDate getDocumentDate() {
        return documentDate;
    }

    public UUID getRetentionPolicyId() {
        return retentionPolicyId;
    }

    public LocalDate getRetentionBasisDate() {
        return retentionBasisDate;
    }

    public LocalDate getRetainUntil() {
        return retainUntil;
    }

    public boolean isLegalHold() {
        return legalHold;
    }

    public Instant getDisposalEligibleAt() {
        return disposalEligibleAt;
    }

    public Instant getDisposedAt() {
        return disposedAt;
    }

    public UUID getCreatedByPersonId() {
        return createdByPersonId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
