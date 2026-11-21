package com.arktall.rh.platform;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PlatformAdminRepository extends JpaRepository<PlatformAdmin, UUID> {

    /** A concessão ativa da pessoa, se houver — no máximo uma (índice único parcial da V4). */
    Optional<PlatformAdmin> findByPersonIdAndRevokedAtIsNull(UUID personId);
}
