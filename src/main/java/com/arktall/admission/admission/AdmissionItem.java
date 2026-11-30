package com.arktall.admission.admission;

import com.arktall.admission.requirement.AdmissionRequirement;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Um item do checklist de uma admissão (V19). Estado só pela {@link AdmissionStateMachine}. */
@Entity
@Table(name = "admission_item")
public class AdmissionItem {

    @Id
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "admission_id", nullable = false)
    private UUID admissionId;

    @Column(name = "requirement_id", nullable = false)
    private UUID requirementId;

    @Column(name = "requirement_version", nullable = false)
    private int requirementVersion;

    @Column(nullable = false)
    private boolean required;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ItemStatus status;

    @Column(name = "return_comment", length = 1000)
    private String returnComment;

    @Column(name = "waive_reason", length = 1000)
    private String waiveReason;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "reviewed_by_membership_id")
    private UUID reviewedByMembershipId;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "acknowledged_at")
    private Instant acknowledgedAt;

    @Column(name = "acknowledged_ip", length = 45)
    private String acknowledgedIp;

    @Column(name = "acknowledged_user_agent", length = 300)
    private String acknowledgedUserAgent;

    @Column(name = "acknowledged_document_id")
    private UUID acknowledgedDocumentId;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected AdmissionItem() {
    }

    AdmissionItem(UUID id, UUID companyId, UUID admissionId, AdmissionRequirement requirement, Instant now) {
        this.id = id;
        this.companyId = companyId;
        this.admissionId = admissionId;
        this.requirementId = requirement.getId();
        this.requirementVersion = requirement.getVersion();
        this.required = requirement.isRequired();
        this.status = ItemStatus.PENDING;
        this.updatedAt = now;
    }

    void submit(Instant now) {
        this.status = AdmissionStateMachine.submitItem(status);
        this.submittedAt = now;
        this.updatedAt = now;
    }

    void approve(UUID reviewer, Instant now) {
        this.status = AdmissionStateMachine.approveItem(status);
        review(reviewer, now);
    }

    void returnWith(String comment, UUID reviewer, Instant now) {
        this.status = AdmissionStateMachine.returnItem(status);
        this.returnComment = comment;
        review(reviewer, now);
    }

    void waive(String reason, UUID reviewer, Instant now) {
        this.status = AdmissionStateMachine.waiveItem(status);
        this.waiveReason = reason;
        review(reviewer, now);
    }

    void acknowledge(String ip, String userAgent, UUID documentId, Instant now) {
        this.acknowledgedAt = now;
        this.acknowledgedIp = ip;
        this.acknowledgedUserAgent = userAgent;
        this.acknowledgedDocumentId = documentId;
        submit(now);
    }

    private void review(UUID reviewer, Instant now) {
        this.reviewedByMembershipId = reviewer;
        this.reviewedAt = now;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public UUID getAdmissionId() {
        return admissionId;
    }

    public UUID getRequirementId() {
        return requirementId;
    }

    public int getRequirementVersion() {
        return requirementVersion;
    }

    public boolean isRequired() {
        return required;
    }

    public ItemStatus getStatus() {
        return status;
    }

    public String getReturnComment() {
        return returnComment;
    }

    public String getWaiveReason() {
        return waiveReason;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public UUID getReviewedByMembershipId() {
        return reviewedByMembershipId;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public Instant getAcknowledgedAt() {
        return acknowledgedAt;
    }

    public String getAcknowledgedIp() {
        return acknowledgedIp;
    }

    public String getAcknowledgedUserAgent() {
        return acknowledgedUserAgent;
    }

    public UUID getAcknowledgedDocumentId() {
        return acknowledgedDocumentId;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
