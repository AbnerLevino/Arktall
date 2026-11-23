package com.arktall.rh.shared.web;

import com.arktall.rh.shared.authorization.CompanyContextArgumentResolver;
import com.arktall.rh.shared.authorization.PlatformAdminContextArgumentResolver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final CompanyContextArgumentResolver companyContextArgumentResolver;
    private final PlatformAdminContextArgumentResolver platformAdminContextArgumentResolver;
    private final List<String> allowedOrigins;

    public WebMvcConfig(CompanyContextArgumentResolver companyContextArgumentResolver,
                         PlatformAdminContextArgumentResolver platformAdminContextArgumentResolver,
                         @Value("${arktall.cors.allowed-origins}") List<String> allowedOrigins) {
        this.companyContextArgumentResolver = companyContextArgumentResolver;
        this.platformAdminContextArgumentResolver = platformAdminContextArgumentResolver;
        this.allowedOrigins = allowedOrigins;
    }

    /**
     * Libera a API para as origens dos dois canais do app (MVP-1, seção 4 do desenho técnico): o Tauri 2 usa
     * {@code tauri://localhost} no Linux/macOS e {@code http://tauri.localhost} no Windows; a web usa a própria
     * URL do site. Lista exata, sem curinga. Sem cookies: o token vai no header {@code Authorization}.
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(allowedOrigins.toArray(String[]::new))
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("Authorization", "Content-Type")
                .allowCredentials(false)
                .maxAge(3600);
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(companyContextArgumentResolver);
        resolvers.add(platformAdminContextArgumentResolver);
    }
}
