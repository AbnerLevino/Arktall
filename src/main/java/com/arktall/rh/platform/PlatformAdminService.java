package com.arktall.rh.platform;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class PlatformAdminService {

    private final PlatformAdminRepository platformAdminRepository;

    public PlatformAdminService(PlatformAdminRepository platformAdminRepository) {
        this.platformAdminRepository = platformAdminRepository;
    }

    public PlatformAdmin grant(UUID personId, UUID grantedBy) {
        Instant now = Instant.now();
        PlatformAdmin existing = platformAdminRepository.findByPersonId(personId).orElse(null);
        if (existing == null) {
            PlatformAdmin platformAdmin = new PlatformAdmin(UUID.randomUUID(), personId, grantedBy, now);
            return platformAdminRepository.save(platformAdmin);
        }
        if (existing.isActive()) {
            throw new PersonAlreadyPlatformAdminException(personId);
        }
        existing.reactivate(grantedBy, now);
        return platformAdminRepository.save(existing);
    }

    public void revoke(UUID personId) {
        PlatformAdmin platformAdmin = activeAdminFor(personId);
        platformAdmin.revoke(Instant.now());
        platformAdminRepository.save(platformAdmin);
    }

    public boolean isActivePlatformAdmin(UUID personId) {
        return platformAdminRepository.findByPersonId(personId)
                .map(PlatformAdmin::isActive)
                .orElse(false);
    }

    private PlatformAdmin activeAdminFor(UUID personId) {
        PlatformAdmin platformAdmin = platformAdminRepository.findByPersonId(personId)
                .orElseThrow(() -> new PlatformAdminNotFoundException(personId));
        if (!platformAdmin.isActive()) {
            throw new PlatformAdminNotFoundException(personId);
        }
        return platformAdmin;
    }
}
