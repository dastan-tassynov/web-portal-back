package com.centernit.webportal.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer{
    @Value("${storage.adv-dir}")
    private String advDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Убедитесь, что advDir заканчивается на /
        String path = advDir.endsWith("/") || advDir.endsWith("\\") ? advDir : advDir + "/";

        registry.addResourceHandler("/api/public/advertisements/images/**")
                .addResourceLocations("file:" + path);
    }
}
