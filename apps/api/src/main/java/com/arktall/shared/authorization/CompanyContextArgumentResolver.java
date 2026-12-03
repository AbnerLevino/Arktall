package com.arktall.shared.authorization;

import com.arktall.company.Company;
import com.arktall.company.CompanyService;
import com.arktall.identity.session.AccessTokenService;
import com.arktall.membership.Membership;
import com.arktall.membership.MembershipRepository;
import com.arktall.shared.authorization.exception.CompanyNotActiveException;
import com.arktall.shared.authorization.exception.NotAuthorizedForCompanyException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.HandlerMapping;

import java.util.Arrays;
import java.util.Map;
import java.util.UUID;

/**
 * Autorização por recurso (sem empresa guardada em sessão): resolve um parâmetro {@link CompanyContext} lendo o
 * {@code companyId} do próprio path da URL e o token de acesso do header, e confirma — a cada requisição — que a
 * pessoa autenticada tem vínculo de funcionário ativo naquela empresa (com o papel exigido, se houver
 * {@link RequireRole}) e que a empresa está {@code ACTIVE}.
 */
@Component
public class CompanyContextArgumentResolver implements HandlerMethodArgumentResolver {

    private final AccessTokenService accessTokenService;
    private final MembershipRepository membershipRepository;
    private final CompanyService companyService;

    public CompanyContextArgumentResolver(AccessTokenService accessTokenService,
                                           MembershipRepository membershipRepository,
                                           CompanyService companyService) {
        this.accessTokenService = accessTokenService;
        this.membershipRepository = membershipRepository;
        this.companyService = companyService;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.getParameterType().equals(CompanyContext.class);
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                   NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        UUID personId = BearerTokenExtractor.extractPersonId(request, accessTokenService);
        UUID companyId = extractCompanyId(request);

        Company company = companyService.findById(companyId);
        if (!company.isActive()) {
            throw new CompanyNotActiveException(companyId);
        }

        Membership membership = membershipRepository.findByPersonIdAndCompanyIdAndEndDateIsNull(personId, companyId)
                .filter(Membership::isEmployee)
                .orElseThrow(() -> new NotAuthorizedForCompanyException(personId, companyId));

        RequireRole requireRole = parameter.getParameterAnnotation(RequireRole.class);
        if (requireRole != null && !Arrays.asList(requireRole.value()).contains(membership.getRole())) {
            throw new NotAuthorizedForCompanyException(personId, companyId);
        }

        return new CompanyContext(personId, companyId, membership);
    }

    private UUID extractCompanyId(HttpServletRequest request) {
        @SuppressWarnings("unchecked")
        Map<String, String> pathVariables = (Map<String, String>) request.getAttribute(
                HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        String raw = pathVariables == null ? null : pathVariables.get("companyId");
        if (raw == null) {
            throw new IllegalStateException(
                    "CompanyContext usado num endpoint sem {companyId} no path");
        }
        return UUID.fromString(raw);
    }
}
