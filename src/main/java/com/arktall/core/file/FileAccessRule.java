package com.arktall.core.file;

import com.arktall.shared.authorization.MemberContext;

/**
 * Regra que libera o download de um arquivo para quem não é HR/ADMIN (ex.: o próprio colaborador vendo um documento
 * seu). Cada peça que guarda arquivos contribui com a sua regra; basta uma liberar.
 */
public interface FileAccessRule {

    boolean canRead(MemberContext context, StoredFile file);
}
