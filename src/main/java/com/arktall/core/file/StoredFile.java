package com.arktall.core.file;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Metadados de um arquivo (V13). */
@Entity
@Table(name = "stored_file")
public class StoredFile {

    @Id
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "storage_key", nullable = false, length = 200)
    private String storageKey;

    @Column(name = "original_name", nullable = false, length = 255)
    private String originalName;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(nullable = false, length = 64)
    private String sha256;

    @Column(name = "uploaded_by_person_id")
    private UUID uploadedByPersonId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "content_deleted_at")
    private Instant contentDeletedAt;

    protected StoredFile() {
    }

    public StoredFile(UUID id, UUID companyId, String storageKey, String originalName, String contentType,
                      long sizeBytes, String sha256, UUID uploadedByPersonId, Instant createdAt) {
        this.id = id;
        this.companyId = companyId;
        this.storageKey = storageKey;
        this.originalName = originalName;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.sha256 = sha256;
        this.uploadedByPersonId = uploadedByPersonId;
        this.createdAt = createdAt;
    }

    void markContentDeleted(Instant now) {
        this.contentDeletedAt = now;
    }

    public boolean hasContent() {
        return contentDeletedAt == null;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    String getStorageKey() {
        return storageKey;
    }

    public String getOriginalName() {
        return originalName;
    }

    public String getContentType() {
        return contentType;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public String getSha256() {
        return sha256;
    }

    public UUID getUploadedByPersonId() {
        return uploadedByPersonId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getContentDeletedAt() {
        return contentDeletedAt;
    }
}
