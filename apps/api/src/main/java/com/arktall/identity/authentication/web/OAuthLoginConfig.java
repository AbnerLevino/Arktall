package com.arktall.identity.authentication.web;

import com.arktall.identity.authentication.ExternalLoginService;
import com.arktall.identity.authentication.ExternalProvider;
import com.arktall.identity.session.LoginHandoffService;
import com.arktall.shared.web.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Login com Google e Microsoft (DEC-RH-81). Cadeia própria, só para {@code /oauth2/**} e {@code /login/oauth2/**},
 * vindo antes da cadeia da API: o OAuth precisa de uma sessão HTTP curta para guardar o "state" entre ida e volta ao
 * provedor; a API continua sem sessão. Ao voltar do provedor, decide a pessoa, emite o código de uso único e manda as
 * telas para {@code /entrar/retorno?code=...}; a sessão HTTP morre ali mesmo.
 */
@Configuration
public class OAuthLoginConfig {

    private static final Logger log = LoggerFactory.getLogger(OAuthLoginConfig.class);

    @Bean
    @Order(1)
    SecurityFilterChain oauthLogin(HttpSecurity http, ExternalLoginService externalLoginService,
                                   LoginHandoffService handoffService,
                                   @Value("${arktall.app.base-url}") String appBaseUrl) throws Exception {
        http
                .securityMatcher("/oauth2/**", "/login/oauth2/**")
                .csrf(AbstractHttpConfigurer::disable)  // a ida e a volta são GET protegidos pelo "state" do OAuth
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .authorizeHttpRequests(a -> a.anyRequest().permitAll())
                .oauth2Login(o -> o
                        .successHandler(onSuccess(externalLoginService, handoffService, appBaseUrl))
                        .failureHandler(onFailure(appBaseUrl)));
        return http.build();
    }

    static AuthenticationSuccessHandler onSuccess(ExternalLoginService externalLoginService,
                                                  LoginHandoffService handoffService, String appBaseUrl) {
        return (request, response, authentication) -> {
            String target;
            try {
                var token = (OAuth2AuthenticationToken) authentication;
                var provider = ExternalProvider.fromRegistrationId(token.getAuthorizedClientRegistrationId());
                var user = (OidcUser) authentication.getPrincipal();
                var personId = externalLoginService.resolvePerson(provider, user.getSubject(), user.getClaims());
                target = UriComponentsBuilder.fromHttpUrl(appBaseUrl).path("/entrar/retorno")
                        .queryParam("code", handoffService.issue(personId)).build().toUriString();
            } catch (ApiException ex) {
                target = errorTarget(appBaseUrl, "email-nao-verificado");
            }
            endHttpSession(request);
            response.sendRedirect(target);
        };
    }

    static AuthenticationFailureHandler onFailure(String appBaseUrl) {
        return (request, response, ex) -> {
            // Sem dado pessoal no log: só o tipo do erro (cancelado pela pessoa, state inválido, provedor fora…).
            log.info("Login externo falhou: {}", ex.getClass().getSimpleName());
            endHttpSession(request);
            response.sendRedirect(errorTarget(appBaseUrl, "falhou"));
        };
    }

    private static String errorTarget(String appBaseUrl, String error) {
        return UriComponentsBuilder.fromHttpUrl(appBaseUrl).path("/entrar").queryParam("erro", error).build().toUriString();
    }

    private static void endHttpSession(HttpServletRequest request) {
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }
}
