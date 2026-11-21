package com.arktall.rh.shared.authorization;

import java.util.UUID;

/**
 * Resolvido pelo {@link PlatformAdminContextArgumentResolver}: confirma que quem chamou é administrador de
 * plataforma ativo. {@code platformAdminId} é a concessão ativa ({@code platform_admin.id}) — é ela que entra
 * como autor nos registros administrativos (ex.: {@code company_status_change}), já que uma pessoa pode ter
 * várias concessões ao longo do tempo (DEC-RH-19).
 */
public record PlatformAdminContext(UUID personId, UUID platformAdminId) {
}
