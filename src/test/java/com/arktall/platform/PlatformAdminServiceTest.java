package com.arktall.platform;

import com.arktall.platform.exception.PersonAlreadyPlatformAdminException;
import com.arktall.platform.exception.PlatformAdminNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PlatformAdminServiceTest {

    private final PlatformAdminRepository platformAdminRepository = mock(PlatformAdminRepository.class);
    private final PlatformAdminService platformAdminService = new PlatformAdminService(platformAdminRepository);

    @Test
    void grantsAccessToNewPerson() {
        UUID personId = UUID.randomUUID();
        UUID grantedBy = UUID.randomUUID();
        when(platformAdminRepository.findByPersonIdAndRevokedAtIsNull(personId)).thenReturn(Optional.empty());
        when(platformAdminRepository.save(any(PlatformAdmin.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PlatformAdmin granted = platformAdminService.grant(personId, grantedBy);

        assertThat(granted.isActive()).isTrue();
        assertThat(granted.getPersonId()).isEqualTo(personId);
        assertThat(granted.getGrantedBy()).isEqualTo(grantedBy);
    }

    @Test
    void rejectsGrantingToAlreadyActiveAdmin() {
        UUID personId = UUID.randomUUID();
        PlatformAdmin existing = new PlatformAdmin(UUID.randomUUID(), personId, UUID.randomUUID(), Instant.now());
        when(platformAdminRepository.findByPersonIdAndRevokedAtIsNull(personId)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> platformAdminService.grant(personId, UUID.randomUUID()))
                .isInstanceOf(PersonAlreadyPlatformAdminException.class);

        verify(platformAdminRepository, never()).save(any());
    }

    @Test
    void regrantingAfterRevocationCreatesNewRowAndKeepsTheOldOne() {
        UUID personId = UUID.randomUUID();
        PlatformAdmin revoked = new PlatformAdmin(UUID.randomUUID(), personId, UUID.randomUUID(), Instant.now());
        UUID revokedBy = UUID.randomUUID();
        revoked.revoke(revokedBy, Instant.now());
        when(platformAdminRepository.findByPersonIdAndRevokedAtIsNull(personId)).thenReturn(Optional.empty());
        when(platformAdminRepository.save(any(PlatformAdmin.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PlatformAdmin regranted = platformAdminService.grant(personId, UUID.randomUUID());

        assertThat(regranted.getId()).isNotEqualTo(revoked.getId());
        assertThat(regranted.isActive()).isTrue();
        assertThat(revoked.isActive()).isFalse();
        assertThat(revoked.getRevokedBy()).isEqualTo(revokedBy);
    }

    @Test
    void revokesActiveAdminRecordingWhoRevoked() {
        UUID personId = UUID.randomUUID();
        UUID revokedBy = UUID.randomUUID();
        PlatformAdmin existing = new PlatformAdmin(UUID.randomUUID(), personId, UUID.randomUUID(), Instant.now());
        when(platformAdminRepository.findByPersonIdAndRevokedAtIsNull(personId)).thenReturn(Optional.of(existing));
        when(platformAdminRepository.save(any(PlatformAdmin.class))).thenAnswer(invocation -> invocation.getArgument(0));

        platformAdminService.revoke(personId, revokedBy);

        ArgumentCaptor<PlatformAdmin> captor = ArgumentCaptor.forClass(PlatformAdmin.class);
        verify(platformAdminRepository).save(captor.capture());
        assertThat(captor.getValue().isActive()).isFalse();
        assertThat(captor.getValue().getRevokedBy()).isEqualTo(revokedBy);
        assertThat(captor.getValue().getRevokedAt()).isNotNull();
    }

    @Test
    void rejectsRevokingPersonWithoutActiveGrant() {
        UUID personId = UUID.randomUUID();
        when(platformAdminRepository.findByPersonIdAndRevokedAtIsNull(personId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> platformAdminService.revoke(personId, UUID.randomUUID()))
                .isInstanceOf(PlatformAdminNotFoundException.class);
    }
}
