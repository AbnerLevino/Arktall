package com.arktall.admission.web.dto;

import com.arktall.core.document.Document;
import com.arktall.core.document.DocumentOrigin;
import com.arktall.core.file.StoredFile;

import java.time.Instant;
import java.util.UUID;

public record DocumentResponse(UUID id, String documentTypeCode, DocumentOrigin origin, UUID fileId,
                               String fileName, String contentType, long sizeBytes, Integer templateVersion,
                               UUID supersedesDocumentId, boolean superseded, Instant createdAt) {
    public static DocumentResponse of(Document d, StoredFile f, boolean superseded) {
        return new DocumentResponse(d.getId(), d.getDocumentTypeCode(), d.getOrigin(), d.getFileId(),
                f == null ? null : f.getOriginalName(), f == null ? null : f.getContentType(),
                f == null ? 0 : f.getSizeBytes(), d.getTemplateVersion(), d.getSupersedesDocumentId(),
                superseded, d.getCreatedAt());
    }
}
