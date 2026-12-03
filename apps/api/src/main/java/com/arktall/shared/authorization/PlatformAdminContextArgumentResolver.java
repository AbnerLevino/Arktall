package com.arktall.shared.authorization;

import com.arktall.identity.session.AccessTokenService;
import com.arktall.platform.PlatformAdminService;
import com.arktall.shared.authorization.exception.NotAuthorizedAsPlatformAdminException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.util.UUID;

/**
 * Resolve um parâmetro {@link PlatformAdminContext} para endpoints que não são de uma empresa específica (ex.:
 * criar empresa cliente), confirmando que quem chamou é administrador de plataforma ativo.
 */
@Component
public class PlatformAdminContextArgumentResolver implements HandlerMethodArgumentResolver {

    private final AccessTokenService accessTokenService;
    private final PlatformAdminService platformAdminService;

    public PlatformAdminContextArgumentResolver(AccessTokenService accessTokenService,
                                                 PlatformAdminService platformAdminService) {
        this.accessTokenService = accessTokenService;
        this.platformAdminService = platformAdminService;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.getParameterType().equals(PlatformAdminContext.class);
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                   NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        UUID personId = BearerTokenExtractor.extractPersonId(request, accessTokenService);
        return platformAdminService.findActive(personId)
                .map(grant -> new PlatformAdminContext(personId, grant.getId()))
                .orElseThrow(() -> new NotAuthorizedAsPlatformAdminException(personId));
    }
}
