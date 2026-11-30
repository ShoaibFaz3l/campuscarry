package com.campuscarry.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Serves locally-stored uploads (student ID photos, purchase receipts,
 * dispute evidence, avatars) back out over HTTP. {@code /files/**} is
 * permitted anonymously in {@link SecurityConfig} since these URLs are
 * unguessable (UUID filenames) and are meant to be embeddable in the UI
 * without an auth header.
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final AppProperties.Storage storageProperties;

    public WebMvcConfig(AppProperties.Storage storageProperties) {
        this.storageProperties = storageProperties;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/files/student-ids/**")
                .addResourceLocations(toFileLocation(storageProperties.getStudentIdDir()));

        registry.addResourceHandler("/files/avatars/**")
                .addResourceLocations(toFileLocation(storageProperties.getAvatarDir()));

        registry.addResourceHandler("/files/receipts/**")
                .addResourceLocations(toFileLocation(storageProperties.getReceiptsDir()));

        registry.addResourceHandler("/files/dispute-evidence/**")
                .addResourceLocations(toFileLocation(storageProperties.getDisputeEvidenceDir()));
    }

    private String toFileLocation(String dir) {
        String normalized = dir.endsWith("/") ? dir : dir + "/";
        return "file:" + normalized;
    }
}
