package org.dromara.biz.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class LocalFileWebConfig implements WebMvcConfigurer {

    @Value("${app.local-file.upload-dir:D:/2026/CC/RuoYi-Vue-Plus/sql/upload}")
    private String uploadDir;

    @Value("${app.local-file.url-prefix:/local-file}")
    private String urlPrefix;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = uploadDir.endsWith("/") ? uploadDir : uploadDir + "/";
        if (!location.startsWith("file:")) {
            location = "file:" + location;
        }
        String pattern = urlPrefix.endsWith("/") ? urlPrefix + "**" : urlPrefix + "/**";
        registry.addResourceHandler(pattern).addResourceLocations(location);
    }
}
