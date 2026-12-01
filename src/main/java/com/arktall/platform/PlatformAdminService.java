package com.arktall.platform;

import com.arktall.platform.exception.PersonAlreadyPlatformAdminException;
import com.arktall.platform.exception.PlatformAdminNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class PlatformAdminService {

    private final PlatformAdminRepository platformAdminRepository;

    public PlatformAdminService(PlatformAdminRepository platformAdminRepository) {
        this.platformAdminRepository = platformAdminRepository;
    }

    /**
     * Concede acesso de plataforma. Sempre cria uma linha nova — inclusive para quem já teve acesso e foi
     * revogado — para não apagar o histórico da concessão anterior (DEC-RH-19).
     */
    @Transactional
    public PlatformAdmin grant(UUID personId, UUID grantedBy) {
        if (platformAdminRepository.findByPersonIdAndRevokedAtIsNull(personId).isPresent()) {
            throw new PersonAlreadyPlatformAdminException(personId);
        }
        PlatformAdmin platformAdmin = new PlatformAdmin(UUID.randomUUID(), personId, grantedBy, Instant.now());
        return platformAdminRepository.save(platformAdmin);
    }

    @Transactional
    public void revoke(UUID personId, UUID revokedBy) {
        PlatformAdmin platformAdmin = findActive(personId)
                .orElseThrow(() -> new PlatformAdminNotFoundException(personId));
        platformAdmin.revoke(revokedBy, Instant.now());
        platformAdminRepository.save(platformAdmin);
    }

    public Optional<PlatformAdmin> findActive(UUID personId) {
        return platformAdminRepository.findByPersonIdAndRevokedAtIsNull(personId);
    }
}
