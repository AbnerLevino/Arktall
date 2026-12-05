package com.arktall.admission;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Exame admissional (V26, NR-7): agenda e resultado. O ASO é o item da admissão. */
@Entity
@Table(name = "admission_medical_exam")
public class MedicalExam {

    public enum Result { FIT, UNFIT }

    @Id
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "admission_id", nullable = false)
    private UUID admissionId;

    @Column(length = 150)
    private String clinic;

    @Column(name = "scheduled_at")
    private Instant scheduledAt;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Result result;

    @Column(length = 1000)
    private String notes;

    @Column(name = "result_by_membership_id")
    private UUID resultByMembershipId;

    @Column(name = "result_at")
    private Instant resultAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected MedicalExam() {
    }

    MedicalExam(UUID id, UUID companyId, UUID admissionId, Instant now) {
        this.id = id;
        this.companyId = companyId;
        this.admissionId = admissionId;
        this.updatedAt = now;
    }

    void schedule(String clinic, Instant scheduledAt, Instant now) {
        this.clinic = clinic;
        this.scheduledAt = scheduledAt;
        this.updatedAt = now;
    }

    void record(Result result, String notes, UUID by, Instant now) {
        this.result = result;
        this.notes = notes;
        this.resultByMembershipId = by;
        this.resultAt = now;
        this.updatedAt = now;
    }

    public UUID getAdmissionId() {
        return admissionId;
    }

    public String getClinic() {
        return clinic;
    }

    public Instant getScheduledAt() {
        return scheduledAt;
    }

    public Result getResult() {
        return result;
    }

    public String getNotes() {
        return notes;
    }

    public Instant getResultAt() {
        return resultAt;
    }
}
