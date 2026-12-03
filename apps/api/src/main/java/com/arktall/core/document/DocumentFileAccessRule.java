package com.arktall.core.document;

import com.arktall.core.file.FileAccessRule;
import com.arktall.core.file.StoredFile;
import com.arktall.shared.authorization.MemberContext;
import org.springframework.stereotype.Component;

/** O colaborador (ou admitido) lê os arquivos dos documentos do próprio vínculo — ex.: o termo gerado para aceitar. */
@Component
public class DocumentFileAccessRule implements FileAccessRule {

    private final DocumentRepository repository;

    public DocumentFileAccessRule(DocumentRepository repository) {
        this.repository = repository;
    }

    @Override
    public boolean canRead(MemberContext context, StoredFile file) {
        return repository.findFirstByFileId(file.getId())
                .map(document -> document.getMembershipId().equals(context.membership().getId()))
                .orElse(false);
    }
}
