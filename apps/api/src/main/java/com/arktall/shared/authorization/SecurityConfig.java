package com.arktall.shared.authorization;

import com.arktall.identity.session.AccessTokenService;
import com.arktall.shared.web.dto.ApiError;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

import java.time.Instant;

/**
 * Cadeia de segurança da API (DEC-RH-80): sem sessão HTTP, sem CSRF (o token vai no cabeçalho, não em cookie) e
 * **negando por padrão** — só as rotas de {@link PublicRoutes} passam sem token. Responde "quem é você?"; o "você pode
 * isto nesta empresa?" continua nos resolvers de contexto. Roda antes do {@code CompanyRlsFilter}: sem token, nem
 * chega a abrir transação com o {@code company_id} da URL.
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, AccessTokenService accessTokenService,
                                    ObjectMapper objectMapper) throws Exception {
        http
                .cors(Customizer.withDefaults())  // usa a configuração de CORS do WebMvcConfig (e responde o preflight)
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .addFilterBefore(new AccessTokenAuthenticationFilter(accessTokenService),
                        AnonymousAuthenticationFilter.class)
                .exceptionHandling(e -> e.authenticationEntryPoint(unauthorized(objectMapper)))
                .authorizeHttpRequests(auth -> {
                    for (PublicRoutes.Route route : PublicRoutes.CONTROLLER_ROUTES) {
                        auth.requestMatchers(route.method(), route.pattern()).permitAll();
                    }
                    for (PublicRoutes.Route route : PublicRoutes.INFRASTRUCTURE_ROUTES) {
                        if (route.method() == null) {
                            auth.requestMatchers(route.pattern()).permitAll();
                        } else {
                            auth.requestMatchers(route.method(), route.pattern()).permitAll();
                        }
                    }
                    auth.anyRequest().authenticated();
                });
        return http.build();
    }

    /** 401 no mesmo formato e com a mesma mensagem que o {@code ApiExceptionHandler} já usava. */
    private static AuthenticationEntryPoint unauthorized(ObjectMapper objectMapper) {
        return (request, response, ex) -> {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");
            objectMapper.writeValue(response.getOutputStream(), new ApiError(HttpStatus.UNAUTHORIZED.value(),
                    "Token de acesso ausente ou inválido.", Instant.now()));
        };
    }
}
