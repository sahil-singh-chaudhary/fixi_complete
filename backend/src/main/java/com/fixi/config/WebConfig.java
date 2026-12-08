package com.fixi.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final FixiPathResolver pathResolver;

    public WebConfig(FixiPathResolver pathResolver) {
        this.pathResolver = pathResolver;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path uploadPath = pathResolver.uploadRoot();
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(uploadPath.toUri().toString());

        // Live repo frontend (IDE / fixi.frontend.dir) first, then packaged classpath:/static/ from mvn package.
        List<String> locations = new ArrayList<>();
        Path override = pathResolver.frontendOverrideOrNull();
        if (override != null && Files.isDirectory(override)) {
            String uri = override.toUri().toString();
            if (!uri.endsWith("/")) {
                uri = uri + "/";
            }
            locations.add(uri);
        }
        locations.add("classpath:/static/");
        registry.addResourceHandler("/**")
                .addResourceLocations(locations.toArray(String[]::new));
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("forward:/index.html");
    }
}
