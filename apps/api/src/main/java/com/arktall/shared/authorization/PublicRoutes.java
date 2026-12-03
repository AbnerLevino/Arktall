package com.arktall.shared.authorization;

import org.springframework.http.HttpMethod;

import java.util.List;

/**
 * A lista única de rotas que não exigem token (DEC-RH-80). Tudo o que não está aqui é negado sem token válido.
 * O {@code SecurityConfig} libera exatamente estas rotas, e o teste de arquitetura confere que toda rota de controller
 * sem contexto de autenticação está nesta lista — e que nada aqui ficou órfão.
 */
public final class PublicRoutes {

    /** Rotas públicas atendidas por controllers do Arktall. */
    public static final List<Route> CONTROLLER_ROUTES = List.of(
            new Route(HttpMethod.POST, "/api/sessions"),          // login por senha
            new Route(HttpMethod.POST, "/api/sessions/renew"),    // troca o refresh token por um access token novo
            new Route(HttpMethod.DELETE, "/api/sessions"),        // sair: revoga pelo refresh token do corpo
            new Route(HttpMethod.POST, "/api/sessions/handoff"),  // volta do Google/Microsoft: código de uso único → sessão
            new Route(HttpMethod.GET, "/api/sessions/providers"), // quais botões de login externo mostrar
            new Route(HttpMethod.POST, "/api/persons"),           // criar conta
            new Route(HttpMethod.POST, "/api/invites/preview"));  // ver de quem é o convite antes de entrar

    /** Rotas públicas de infraestrutura, fora dos controllers. */
    public static final List<Route> INFRASTRUCTURE_ROUTES = List.of(
            new Route(HttpMethod.GET, "/actuator/health"),        // DEC-RH-84: saúde, sem detalhes
            new Route(null, "/error"));                           // página de erro do Spring Boot (nunca esconder o erro real com 401)

    private PublicRoutes() {
    }

    /** Método nulo = qualquer método. */
    public record Route(HttpMethod method, String pattern) {
    }
}
