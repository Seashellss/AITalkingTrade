package com.aidata.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Autowired
    private ApiAccessInterceptor apiAccessInterceptor;

    @Autowired
    private JwtInterceptor jwtInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(apiAccessInterceptor)
                .addPathPatterns("/api/**");

        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                        "/api/conversation/market",
                        "/api/conversation/market/**",
                        "/api/listing/market",
                        "/api/listing/market/**",
                        "/api/listing/intent",
                        "/api/payment/callback/**",
                        "/api/user/register",
                        "/api/user/login",
                        "/api/user/wx-login",
                        "/api/user/test-login"
                );
    }
}
