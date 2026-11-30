package com.arktall.core.document;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Modelo de documento versionado (V16). {@code companyId} nulo = modelo da plataforma. */
@Entity
@Table(name = "document_template")
public class DocumentTemplate {

    @Id
    private UUID id;

    @Column(name = "company_id")
    private UUID companyId;

    @Column(nullable = false, length = 60)
    private String code;

    @Column(nullable = false)
    private int version;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "document_type_code", nullable = false, length = 40)
    private String documentTypeCode;

    @Column(nullable = false, columnDefinition = "text")
    private String body;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "variables_schema", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> variablesSchema;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected DocumentTemplate() {
    }

    public DocumentTemplate(UUID id, UUID companyId, String code, int version, String name, String documentTypeCode,
                            String body, Instant createdAt) {
        this.id = id;
        this.companyId = companyId;
        this.code = code;
        this.version = version;
        this.name = name;
        this.documentTypeCode = documentTypeCode;
        this.body = body;
        this.variablesSchema = Map.of();
        this.active = true;
        this.createdAt = createdAt;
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

    public int getVersion() {
        return version;
    }

    public String getName() {
        return name;
    }

    public String getDocumentTypeCode() {
        return documentTypeCode;
    }

    public String getBody() {
        return body;
    }

    public boolean isActive() {
        return active;
    }
}
