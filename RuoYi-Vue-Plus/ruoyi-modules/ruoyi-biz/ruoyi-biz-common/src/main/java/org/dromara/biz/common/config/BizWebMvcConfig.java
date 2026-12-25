package org.dromara.biz.common.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class BizWebMvcConfig implements WebMvcConfigurer {

    private final StoreContextInterceptor storeContextInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(storeContextInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns("/error", "/doc.html", "/webjars/**", "/v3/api-docs/**", "/favicon.ico");
    }
}
