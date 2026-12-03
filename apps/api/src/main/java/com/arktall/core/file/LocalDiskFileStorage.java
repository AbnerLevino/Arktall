package com.arktall.core.file;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * {@link FileStorage} em disco local: {@code <raiz>/<companyId>/<uuid>}. Custo zero; a criptografia em repouso na v1
 * é a do disco do servidor (ADMISSAO-TECNICO §7.2). A chave é validada por padrão fixo, então nunca sai da raiz
 * (sem "..", sem nome original no caminho).
 */
@Component
public class LocalDiskFileStorage implements FileStorage {

    private static final Pattern KEY = Pattern.compile("^[0-9a-f-]{36}/[0-9a-f-]{36}$");

    private final Path root;

    public LocalDiskFileStorage(@Value("${arktall.files.root}") String root) {
        this.root = Path.of(root).toAbsolutePath().normalize();
    }

    @Override
    public String put(UUID companyId, byte[] content) {
        String key = companyId + "/" + UUID.randomUUID();
        Path target = resolve(key);
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, content, StandardOpenOption.CREATE_NEW);
        } catch (IOException ex) {
            throw new UncheckedIOException("Falha ao gravar arquivo", ex);
        }
        return key;
    }

    @Override
    public InputStream get(String storageKey) {
        try {
            return Files.newInputStream(resolve(storageKey));
        } catch (IOException ex) {
            throw new UncheckedIOException("Arquivo não encontrado no armazenamento", ex);
        }
    }

    @Override
    public void delete(String storageKey) {
        try {
            Files.deleteIfExists(resolve(storageKey));
        } catch (IOException ex) {
            throw new UncheckedIOException("Falha ao apagar arquivo", ex);
        }
    }

    private Path resolve(String key) {
        if (key == null || !KEY.matcher(key).matches()) {
            throw new IllegalArgumentException("Chave de armazenamento inválida");
        }
        Path path = root.resolve(key).normalize();
        if (!path.startsWith(root)) {
            throw new IllegalArgumentException("Chave de armazenamento inválida");
        }
        return path;
    }
}
