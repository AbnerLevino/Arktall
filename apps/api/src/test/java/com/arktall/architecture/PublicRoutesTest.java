package com.arktall.architecture;

import com.arktall.shared.authorization.AuthenticatedPerson;
import com.arktall.shared.authorization.CompanyContext;
import com.arktall.shared.authorization.MemberContext;
import com.arktall.shared.authorization.PlatformAdminContext;
import com.arktall.shared.authorization.PublicRoutes;
import com.arktall.support.PostgresTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Salvaguarda da DEC-RH-80, sobre as rotas reais registradas no Spring: toda rota de controller ou declara um contexto
 * de autenticação (e o resolver confere empresa e papel), ou está em {@link PublicRoutes} — e a lista pública não tem
 * rota órfã. Assim uma rota nova sem contexto reprova o build em vez de nascer pública.
 */
class PublicRoutesTest extends PostgresTestBase {

    private static final Set<Class<?>> AUTH_CONTEXTS =
            Set.of(AuthenticatedPerson.class, CompanyContext.class, MemberContext.class, PlatformAdminContext.class);

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping handlerMapping;

    @Test
    void everyRouteIsEitherAuthenticatedOrDeclaredPublic() {
        Set<String> declaredPublic = new HashSet<>();
        PublicRoutes.CONTROLLER_ROUTES.forEach(r -> declaredPublic.add(r.method().name() + " " + r.pattern()));

        List<String> undeclared = new ArrayList<>();
        Set<String> publicFound = new HashSet<>();
        for (Map.Entry<RequestMappingInfo, HandlerMethod> e : handlerMapping.getHandlerMethods().entrySet()) {
            if (!e.getValue().getBeanType().getPackageName().startsWith("com.arktall")) {
                continue;  // controllers do próprio Spring (ex.: /error) ficam fora
            }
            if (hasAuthContext(e.getValue())) {
                continue;
            }
            for (String route : routes(e.getKey())) {
                if (declaredPublic.contains(route)) {
                    publicFound.add(route);
                } else {
                    undeclared.add(route + " → " + e.getValue().getShortLogMessage());
                }
            }
        }

        assertThat(undeclared)
                .as("Rotas sem contexto de autenticação e fora do PublicRoutes (nasceriam públicas)")
                .isEmpty();
        assertThat(publicFound)
                .as("Toda rota do PublicRoutes existe e não tem contexto de autenticação")
                .containsExactlyInAnyOrderElementsOf(declaredPublic);
    }

    private static boolean hasAuthContext(HandlerMethod handler) {
        return Arrays.stream(handler.getMethodParameters())
                .map(MethodParameter::getParameterType)
                .anyMatch(AUTH_CONTEXTS::contains);
    }

    private static List<String> routes(RequestMappingInfo info) {
        Set<RequestMethod> methods = info.getMethodsCondition().getMethods();
        List<String> out = new ArrayList<>();
        for (String pattern : info.getPatternValues()) {
            if (methods.isEmpty()) {
                out.add("* " + pattern);
            }
            methods.forEach(m -> out.add(m.name() + " " + pattern));
        }
        return out;
    }
}
