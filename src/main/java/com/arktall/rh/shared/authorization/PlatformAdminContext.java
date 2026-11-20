package com.arktall.rh.shared.authorization;

import java.util.UUID;

/**
 * Resolvido pelo {@link PlatformAdminContextArgumentResolver}: confirma que quem chamou é administrador de
 * plataforma ativo, para endpoints que não são de uma empresa específica (ex.: criar empresa).
 */
public record PlatformAdminContext(UUID personId) {
}
