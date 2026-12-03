package com.arktall.shared.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    /**
     * Todos os resolvers de contexto de autorização do projeto (empresa, platform_admin, pessoa autenticada,
     * vínculo aberto) são beans {@code @Component}; registrá-los pela lista evita esquecer um resolver novo aqui.
     */
    private final List<HandlerMethodArgumentResolver> argumentResolvers;
    private final List<String> allowedOrigins;

    public WebMvcConfig(List<HandlerMethodArgumentResolver> argumentResolvers,
                         @Value("${arktall.cors.allowed-origins}") List<String> allowedOrigins) {
        this.argumentResolvers = argumentResolvers;
        this.allowedOrigins = allowedOrigins;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(allowedOrigins.toArray(String[]::new))
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("Authorization", "Content-Type")
                .exposedHeaders("Content-Disposition")
                .allowCredentials(false)
                .maxAge(3600);
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.addAll(argumentResolvers);
    }
}
