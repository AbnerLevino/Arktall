package com.arktall.rh.platform;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlatformAdminServiceTest {

    private final PlatformAdminRepository platformAdminRepository = mock(PlatformAdminRepository.class);
    private final PlatformAdminService platformAdminService = new PlatformAdminService(platformAdminRepository);

    @Test
    void grantsAccessToNewPerson() {
        UUID personId = UUID.randomUUID();
        UUID grantedBy = UUID.randomUUID();
        when(platformAdminRepository.findByPersonId(personId)).thenReturn(Optional.empty());
        when(platformAdminRepository.save(any(PlatformAdmin.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PlatformAdmin granted = platformAdminService.grant(personId, grantedBy);

        assertThat(granted.isActive()).isTrue();
        assertThat(granted.getPersonId()).isEqualTo(personId);
    }

    @Test
    void rejectsGrantingToAlreadyActiveAdmin() {
        UUID personId = UUID.randomUUID();
        PlatformAdmin existing = new PlatformAdmin(UUID.randomUUID(), personId, UUID.randomUUID(), Instant.now());
        when(platformAdminRepository.findByPersonId(personId)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> platformAdminService.grant(personId, UUID.randomUUID()))
                .isInstanceOf(PersonAlreadyPlatformAdminException.class);
    }

    @Test
    void reactivatesRevokedAdmin() {
        UUID personId = UUID.randomUUID();
        PlatformAdmin existing = new PlatformAdmin(UUID.randomUUID(), personId, UUID.randomUUID(), Instant.now());
        existing.revoke(Instant.now());
        when(platformAdminRepository.findByPersonId(personId)).thenReturn(Optional.of(existing));
        when(platformAdminRepository.save(any(PlatformAdmin.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PlatformAdmin reactivated = platformAdminService.grant(personId, UUID.randomUUID());

        assertThat(reactivated.isActive()).isTrue();
    }

    @Test
    void revokesActiveAdmin() {
        UUID personId = UUID.randomUUID();
        PlatformAdmin existing = new PlatformAdmin(UUID.randomUUID(), personId, UUID.randomUUID(), Instant.now());
        when(platformAdminRepository.findByPersonId(personId)).thenReturn(Optional.of(existing));
        when(platformAdminRepository.save(any(PlatformAdmin.class))).thenAnswer(invocation -> invocation.getArgument(0));

        platformAdminService.revoke(personId);

        assertThat(existing.isActive()).isFalse();
    }

    @Test
    void rejectsRevokingUnknownPerson() {
        UUID personId = UUID.randomUUID();
        when(platformAdminRepository.findByPersonId(personId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> platformAdminService.revoke(personId))
                .isInstanceOf(PlatformAdminNotFoundException.class);
    }
}
