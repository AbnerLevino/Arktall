package com.arktall.rh.shared.web;

import com.arktall.rh.shared.authorization.CompanyContextArgumentResolver;
import com.arktall.rh.shared.authorization.PlatformAdminContextArgumentResolver;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final CompanyContextArgumentResolver companyContextArgumentResolver;
    private final PlatformAdminContextArgumentResolver platformAdminContextArgumentResolver;

    public WebMvcConfig(CompanyContextArgumentResolver companyContextArgumentResolver,
                         PlatformAdminContextArgumentResolver platformAdminContextArgumentResolver) {
        this.companyContextArgumentResolver = companyContextArgumentResolver;
        this.platformAdminContextArgumentResolver = platformAdminContextArgumentResolver;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(companyContextArgumentResolver);
        resolvers.add(platformAdminContextArgumentResolver);
    }
}
