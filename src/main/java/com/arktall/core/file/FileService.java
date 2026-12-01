package com.arktall.core.file;

import com.arktall.core.audit.Actor;
import com.arktall.core.audit.AuditAction;
import com.arktall.core.audit.AuditService;
import com.arktall.core.file.exception.FileNotFoundException;
import com.arktall.core.file.exception.FileRejectedException;
import com.arktall.membership.MembershipRole;
import com.arktall.shared.authorization.MemberContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Collection;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Arquivos do núcleo (DA-08): validação (tipo real pelos bytes, tamanho), sha256, gravação no {@link FileStorage} e
 * leitura autorizada e auditada. Usado pela admissão agora e por Acessos/TI depois.
 */
@Service
public class FileService {

    public static final long MAX_UPLOAD_BYTES = 10L * 1024 * 1024;
    public static final String ENTITY = "stored_file";

    private final StoredFileRepository repository;
    private final FileStorage storage;
    private final AuditService auditService;
    private final List<FileAccessRule> accessRules;

    public FileService(StoredFileRepository repository, FileStorage storage, AuditService auditService,
                       List<FileAccessRule> accessRules) {
        this.repository = repository;
        this.storage = storage;
        this.auditService = auditService;
        this.accessRules = accessRules;
    }

    /** Upload de pessoa: só PDF, JPEG e PNG até 10 MB, conferidos pelos bytes. */
    @Transactional(propagation = Propagation.MANDATORY)
    public StoredFile storeUpload(UUID companyId, UUID uploaderPersonId, String originalName, byte[] content) {
        if (content == null || content.length == 0) {
            throw new FileRejectedException("O arquivo está vazio.");
        }
        if (content.length > MAX_UPLOAD_BYTES) {
            throw new FileRejectedException("O arquivo passa de 10 MB.");
        }
        FileType type = FileType.detect(content).filter(t -> t != FileType.ZIP).orElseThrow(() ->
                new FileRejectedException(FileType.looksLikeHeic(content)
                        ? "Fotos HEIC (padrão do iPhone) ainda não são aceitas. Envie em JPEG ou PDF — na câmera "
                        + "do iPhone: Ajustes › Câmera › Formatos › Mais Compatível."
                        : "Envie um arquivo PDF, JPEG ou PNG."));
        return save(companyId, uploaderPersonId, sanitizeName(originalName, type), type, content);
    }

    /** Arquivo gerado pelo sistema (PDF de documento, ZIP do pacote). */
    @Transactional(propagation = Propagation.MANDATORY)
    public StoredFile storeGenerated(UUID companyId, UUID byPersonId, String name, FileType type, byte[] content) {
        return save(companyId, byPersonId, sanitizeName(name, type), type, content);
    }

    @Transactional(readOnly = true)
    public StoredFile find(UUID companyId, UUID fileId) {
        return repository.findById(fileId)
                .filter(file -> file.getCompanyId().equals(companyId))
                .orElseThrow(FileNotFoundException::new);
    }

    /** Metadados de vários arquivos da empresa (para montar listas na tela); conteúdo não é lido. */
    @Transactional(readOnly = true)
    public List<StoredFile> findAll(UUID companyId, Collection<UUID> fileIds) {
        return repository.findAllById(fileIds).stream()
                .filter(file -> file.getCompanyId().equals(companyId))
                .toList();
    }

    /**
     * Download autorizado (nunca link público): HR/ADMIN da empresa, quem enviou, ou uma {@link FileAccessRule} que
     * libere. Toda leitura vira auditoria.
     */
    @Transactional
    public Download open(MemberContext context, UUID fileId) {
        StoredFile file = find(context.companyId(), fileId);
        if (!canRead(context, file) || !file.hasContent()) {
            throw new FileNotFoundException();
        }
        auditService.record(context.companyId(), new Actor(context.personId(), context.membership().getId()),
                AuditAction.DOWNLOAD_FILE, ENTITY, file.getId(), Map.of());
        return new Download(file, storage.get(file.getStorageKey()));
    }

    /** Lê o conteúdo para uso interno (montar o ZIP ao contador); quem chama audita a ação maior. */
    @Transactional(propagation = Propagation.MANDATORY)
    public InputStream readInternal(StoredFile file) {
        return storage.get(file.getStorageKey());
    }

    /** Descarte aprovado (retenção): apaga o conteúdo, mantém os metadados. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void deleteContent(StoredFile file) {
        storage.delete(file.getStorageKey());
        file.markContentDeleted(Instant.now());
        repository.save(file);
    }

    private boolean canRead(MemberContext context, StoredFile file) {
        MembershipRole role = context.membership().getRole();
        if (role == MembershipRole.HR || role == MembershipRole.ADMIN) {
            return true;
        }
        if (context.personId().equals(file.getUploadedByPersonId())) {
            return true;
        }
        return accessRules.stream().anyMatch(rule -> rule.canRead(context, file));
    }

    private StoredFile save(UUID companyId, UUID personId, String name, FileType type, byte[] content) {
        String key = storage.put(companyId, content);
        return repository.save(new StoredFile(UUID.randomUUID(), companyId, key, name, type.contentType(),
                content.length, sha256(content), personId, Instant.now()));
    }

    static String sanitizeName(String name, FileType type) {
        String base = name == null ? "" : name.replace('\\', '/');
        base = base.substring(base.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}\"<>|:*?]", "").strip();
        if (base.isEmpty()) {
            base = "arquivo." + type.extension();
        }
        return base.length() > 255 ? base.substring(base.length() - 255) : base;
    }

    static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public record Download(StoredFile file, InputStream content) {
    }
}
