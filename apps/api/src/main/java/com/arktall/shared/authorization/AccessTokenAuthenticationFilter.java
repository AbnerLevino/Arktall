package com.arktall.shared.authorization;

import com.arktall.identity.session.AccessTokenService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

/**
 * Lê o access token do cabeçalho {@code Authorization: Bearer ...} e, se for válido, registra a pessoa no
 * {@code SecurityContext} (DEC-RH-80). Não recusa nada: token ausente ou inválido só deixa a requisição sem
 * autenticação, e quem decide é a regra da {@code SecurityFilterChain} (rota pública passa; o resto recebe 401).
 * Não é {@code @Component} de propósito: se fosse, o Spring Boot também o registraria fora da cadeia de segurança.
 */
class AccessTokenAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final AccessTokenService accessTokenService;

    AccessTokenAuthenticationFilter(AccessTokenService accessTokenService) {
        this.accessTokenService = accessTokenService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith(BEARER_PREFIX)) {
            try {
                UUID personId = accessTokenService.parseSubject(header.substring(BEARER_PREFIX.length()));
                // Sem papéis aqui: papel é por empresa e quem confere é o resolver de contexto (DEC-RH-09).
                var authentication = UsernamePasswordAuthenticationToken.authenticated(personId, null, List.of());
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (RuntimeException ex) {
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }
}
