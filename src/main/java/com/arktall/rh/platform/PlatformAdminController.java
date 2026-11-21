package com.arktall.rh.platform;

import com.arktall.rh.shared.authorization.PlatformAdminContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/platform-admins")
public class PlatformAdminController {

    private final PlatformAdminService platformAdminService;

    public PlatformAdminController(PlatformAdminService platformAdminService) {
        this.platformAdminService = platformAdminService;
    }

    @PostMapping
    public ResponseEntity<PlatformAdminResponse> grant(PlatformAdminContext admin,
                                                         @Valid @RequestBody GrantPlatformAdminRequest request) {
        PlatformAdmin granted = platformAdminService.grant(request.personId(), admin.personId());
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(granted));
    }

    @DeleteMapping("/{personId}")
    public ResponseEntity<Void> revoke(PlatformAdminContext admin, @PathVariable UUID personId) {
        platformAdminService.revoke(personId, admin.personId());
        return ResponseEntity.noContent().build();
    }

    private PlatformAdminResponse toResponse(PlatformAdmin platformAdmin) {
        return new PlatformAdminResponse(platformAdmin.getId(), platformAdmin.getPersonId(),
                platformAdmin.getGrantedBy(), platformAdmin.getGrantedAt());
    }

    public record GrantPlatformAdminRequest(@NotNull UUID personId) {
    }

    public record PlatformAdminResponse(UUID id, UUID personId, UUID grantedBy, Instant grantedAt) {
    }
}
