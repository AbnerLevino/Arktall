package com.arktall.core.file;

import java.io.InputStream;
import java.util.UUID;

/**
 * Onde o conteúdo dos arquivos mora (DA-08). v1: disco local ({@link LocalDiskFileStorage}); depois, uma
 * implementação compatível com S3 atrás da mesma interface. A chave é opaca e separada por empresa.
 */
public interface FileStorage {

    /** Guarda o conteúdo e devolve a chave opaca. */
    String put(UUID companyId, byte[] content);

    InputStream get(String storageKey);

    void delete(String storageKey);
}
