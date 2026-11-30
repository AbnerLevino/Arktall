package com.arktall.core.document;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.time.LocalDate;
import java.util.UUID;

/** Política de retenção da plataforma (V15), só leitura para o app. */
@Entity
@Immutable
@Table(name = "retention_policy")
public class RetentionPolicy {

    public static final String ANY_DOCUMENT = "*";

    @Id
    private UUID id;

    @Column(nullable = false, length = 40)
    private String code;

    @Column(name = "document_type_code", nullable = false, length = 40)
    private String documentTypeCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RetentionTrigger trigger;

    @Column(name = "duration_years")
    private Integer durationYears;

    @Column(name = "min_years_after_termination")
    private Integer minYearsAfterTermination;

    @Column(name = "legal_basis", nullable = false, length = 300)
    private String legalBasis;

    @Column(name = "valid_from", nullable = false)
    private LocalDate validFrom;

    @Column(nullable = false, length = 20)
    private String status;

    protected RetentionPolicy() {
    }

    public RetentionPolicy(UUID id, String code, String documentTypeCode, RetentionTrigger trigger,
                           Integer durationYears, Integer minYearsAfterTermination, String legalBasis,
                           LocalDate validFrom, String status) {
        this.id = id;
        this.code = code;
        this.documentTypeCode = documentTypeCode;
        this.trigger = trigger;
        this.durationYears = durationYears;
        this.minYearsAfterTermination = minYearsAfterTermination;
        this.legalBasis = legalBasis;
        this.validFrom = validFrom;
        this.status = status;
    }

    public UUID getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getDocumentTypeCode() {
        return documentTypeCode;
    }

    public RetentionTrigger getTrigger() {
        return trigger;
    }

    public Integer getDurationYears() {
        return durationYears;
    }

    public Integer getMinYearsAfterTermination() {
        return minYearsAfterTermination;
    }

    public String getLegalBasis() {
        return legalBasis;
    }

    public LocalDate getValidFrom() {
        return validFrom;
    }

    public String getStatus() {
        return status;
    }
}
