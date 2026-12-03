package com.arktall.shared.authorization;

import com.arktall.identity.session.AccessTokenService;
import com.arktall.platform.PlatformAdmin;
import com.arktall.platform.PlatformAdminService;
import com.arktall.shared.authorization.exception.MissingOrInvalidAccessTokenException;
import com.arktall.shared.authorization.exception.NotAuthorizedAsPlatformAdminException;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.web.context.request.NativeWebRequest;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlatformAdminContextArgumentResolverTest {

    private final AccessTokenService accessTokenService = mock(AccessTokenService.class);
    private final PlatformAdminService platformAdminService = mock(PlatformAdminService.class);
    private final PlatformAdminContextArgumentResolver resolver =
            new PlatformAdminContextArgumentResolver(accessTokenService, platformAdminService);

    @Test
    void resolvesContextForActivePlatformAdmin() {
        UUID personId = UUID.randomUUID();
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("Authorization")).thenReturn("Bearer valid-token");
        when(accessTokenService.parseSubject("valid-token")).thenReturn(personId);
        PlatformAdmin grant = new PlatformAdmin(UUID.randomUUID(), personId, UUID.randomUUID(), Instant.now());
        when(platformAdminService.findActive(personId)).thenReturn(Optional.of(grant));

        Object result = resolver.resolveArgument(null, null, nativeRequest(request), null);

        assertThat(result).isEqualTo(new PlatformAdminContext(personId, grant.getId()));
    }

    @Test
    void rejectsPersonWhoIsNotPlatformAdmin() {
        UUID personId = UUID.randomUUID();
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("Authorization")).thenReturn("Bearer valid-token");
        when(accessTokenService.parseSubject("valid-token")).thenReturn(personId);
        when(platformAdminService.findActive(personId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> resolver.resolveArgument(null, null, nativeRequest(request), null))
                .isInstanceOf(NotAuthorizedAsPlatformAdminException.class);
    }

    @Test
    void rejectsMissingToken() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("Authorization")).thenReturn(null);

        assertThatThrownBy(() -> resolver.resolveArgument(null, null, nativeRequest(request), null))
                .isInstanceOf(MissingOrInvalidAccessTokenException.class);
    }

    private NativeWebRequest nativeRequest(HttpServletRequest request) {
        NativeWebRequest webRequest = mock(NativeWebRequest.class);
        when(webRequest.getNativeRequest(HttpServletRequest.class)).thenReturn(request);
        return webRequest;
    }
}
