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

import java.util.Map;
import java.util.UUID;

/** Resolve {@link MemberContext}: token válido + vínculo aberto (qualquer tipo) na empresa ativa da URL. */
@Component
public class MemberContextArgumentResolver implements HandlerMethodArgumentResolver {

    private final AccessTokenService accessTokenService;
    private final MembershipRepository membershipRepository;
    private final CompanyService companyService;

    public MemberContextArgumentResolver(AccessTokenService accessTokenService,
                                         MembershipRepository membershipRepository,
                                         CompanyService companyService) {
        this.accessTokenService = accessTokenService;
        this.membershipRepository = membershipRepository;
        this.companyService = companyService;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.getParameterType().equals(MemberContext.class);
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        UUID personId = BearerTokenExtractor.extractPersonId(request, accessTokenService);
        @SuppressWarnings("unchecked")
        Map<String, String> pathVariables = (Map<String, String>) request.getAttribute(
                HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        String raw = pathVariables == null ? null : pathVariables.get("companyId");
        if (raw == null) {
            throw new IllegalStateException("MemberContext usado num endpoint sem {companyId} no path");
        }
        UUID companyId = UUID.fromString(raw);
        Company company = companyService.findById(companyId);
        if (!company.isActive()) {
            throw new CompanyNotActiveException(companyId);
        }
        Membership membership = membershipRepository.findByPersonIdAndCompanyIdAndEndDateIsNull(personId, companyId)
                .orElseThrow(() -> new NotAuthorizedForCompanyException(personId, companyId));
        return new MemberContext(personId, companyId, membership);
    }
}
