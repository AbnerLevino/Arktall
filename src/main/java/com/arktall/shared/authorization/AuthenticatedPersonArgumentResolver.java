package com.arktall.shared.authorization;

import com.arktall.identity.session.AccessTokenService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/** Resolve {@link AuthenticatedPerson} a partir do header {@code Authorization: Bearer ...}; sem token, 401. */
@Component
public class AuthenticatedPersonArgumentResolver implements HandlerMethodArgumentResolver {

    private final AccessTokenService accessTokenService;

    public AuthenticatedPersonArgumentResolver(AccessTokenService accessTokenService) {
        this.accessTokenService = accessTokenService;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.getParameterType().equals(AuthenticatedPerson.class);
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        return new AuthenticatedPerson(BearerTokenExtractor.extractPersonId(request, accessTokenService));
    }
}
