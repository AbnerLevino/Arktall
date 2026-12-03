package com.arktall.shared.authorization;

import com.arktall.company.Company;
import com.arktall.company.CompanyService;
import com.arktall.company.CompanyStatus;
import com.arktall.identity.session.AccessTokenService;
import com.arktall.membership.Membership;
import com.arktall.membership.MembershipRepository;
import com.arktall.membership.MembershipRole;
import com.arktall.membership.MembershipType;
import com.arktall.shared.authorization.exception.CompanyNotActiveException;
import com.arktall.shared.authorization.exception.MissingOrInvalidAccessTokenException;
import com.arktall.shared.authorization.exception.NotAuthorizedForCompanyException;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.servlet.HandlerMapping;

import java.lang.reflect.Method;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CompanyContextArgumentResolverTest {

    private final AccessTokenService accessTokenService = mock(AccessTokenService.class);
    private final MembershipRepository membershipRepository = mock(MembershipRepository.class);
    private final CompanyService companyService = mock(CompanyService.class);
    private final CompanyContextArgumentResolver resolver =
            new CompanyContextArgumentResolver(accessTokenService, membershipRepository, companyService);

    private final UUID personId = UUID.randomUUID();
    private final UUID companyId = UUID.randomUUID();

    @Test
    void resolvesContextForActiveEmployee() {
        HttpServletRequest request = requestWithTokenAndCompany();
        stubCompany(CompanyStatus.ACTIVE);
        stubMembership(MembershipRole.MEMBER);

        Object result = resolver.resolveArgument(parameterWithoutRole(), null, nativeRequest(request), null);

        assertThat(result).isInstanceOf(CompanyContext.class);
        CompanyContext context = (CompanyContext) result;
        assertThat(context.personId()).isEqualTo(personId);
        assertThat(context.companyId()).isEqualTo(companyId);
    }

    @Test
    void rejectsMissingToken() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("Authorization")).thenReturn(null);

        assertThatThrownBy(() -> resolver.resolveArgument(parameterWithoutRole(), null, nativeRequest(request), null))
                .isInstanceOf(MissingOrInvalidAccessTokenException.class);
    }

    @Test
    void rejectsSuspendedCompany() {
        HttpServletRequest request = requestWithTokenAndCompany();
        stubCompany(CompanyStatus.SUSPENDED);

        assertThatThrownBy(() -> resolver.resolveArgument(parameterWithoutRole(), null, nativeRequest(request), null))
                .isInstanceOf(CompanyNotActiveException.class);
    }

    @Test
    void rejectsPersonWithoutActiveMembership() {
        HttpServletRequest request = requestWithTokenAndCompany();
        stubCompany(CompanyStatus.ACTIVE);
        when(membershipRepository.findByPersonIdAndCompanyIdAndEndDateIsNull(personId, companyId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> resolver.resolveArgument(parameterWithoutRole(), null, nativeRequest(request), null))
                .isInstanceOf(NotAuthorizedForCompanyException.class);
    }

    @Test
    void rejectsWrongRoleWhenRequireRolePresent() {
        HttpServletRequest request = requestWithTokenAndCompany();
        stubCompany(CompanyStatus.ACTIVE);
        stubMembership(MembershipRole.MEMBER);

        assertThatThrownBy(() -> resolver.resolveArgument(parameterRequiringManager(), null, nativeRequest(request), null))
                .isInstanceOf(NotAuthorizedForCompanyException.class);
    }

    @Test
    void allowsMatchingRoleWhenRequireRolePresent() {
        HttpServletRequest request = requestWithTokenAndCompany();
        stubCompany(CompanyStatus.ACTIVE);
        stubMembership(MembershipRole.MANAGER);

        Object result = resolver.resolveArgument(parameterRequiringManager(), null, nativeRequest(request), null);

        assertThat(result).isInstanceOf(CompanyContext.class);
    }

    private HttpServletRequest requestWithTokenAndCompany() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("Authorization")).thenReturn("Bearer valid-token");
        when(accessTokenService.parseSubject("valid-token")).thenReturn(personId);
        when(request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE))
                .thenReturn(Map.of("companyId", companyId.toString()));
        return request;
    }

    private void stubCompany(CompanyStatus status) {
        Company company = new Company(companyId, "Empresa", null, "11.222.333/0001-81", Instant.now());
        if (status != CompanyStatus.ACTIVE) {
            company.changeStatus(status, Instant.now());
        }
        when(companyService.findById(companyId)).thenReturn(company);
    }

    private void stubMembership(MembershipRole role) {
        Membership membership = new Membership(UUID.randomUUID(), personId, companyId, MembershipType.EMPLOYEE,
                role, null, "Cargo", LocalDate.now(), Instant.now());
        when(membershipRepository.findByPersonIdAndCompanyIdAndEndDateIsNull(personId, companyId))
                .thenReturn(Optional.of(membership));
    }

    private NativeWebRequest nativeRequest(HttpServletRequest request) {
        NativeWebRequest webRequest = mock(NativeWebRequest.class);
        when(webRequest.getNativeRequest(HttpServletRequest.class)).thenReturn(request);
        return webRequest;
    }

    private MethodParameter parameterWithoutRole() {
        return methodParameter("noRole");
    }

    private MethodParameter parameterRequiringManager() {
        return methodParameter("requireManager");
    }

    private MethodParameter methodParameter(String methodName) {
        try {
            Method method = DummyController.class.getDeclaredMethod(methodName, CompanyContext.class);
            return new MethodParameter(method, 0);
        } catch (NoSuchMethodException ex) {
            throw new IllegalStateException(ex);
        }
    }

    @SuppressWarnings("unused")
    private static final class DummyController {

        void noRole(CompanyContext context) {
        }

        void requireManager(@RequireRole(MembershipRole.MANAGER) CompanyContext context) {
        }
    }
}
