package com.ecomart.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

/**
 * Cấu hình serve file tĩnh cho ảnh bằng chứng (Phase 3): map /uploads/**
 * tới thư mục lưu trữ local (app.media.evidence-dir). URL chứa UUID khó đoán
 * nên không yêu cầu xác thực khi hiển thị ảnh.
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Value("${app.media.evidence-dir:./uploads/evidence}")
    private String evidenceDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = Path.of(evidenceDir).toAbsolutePath().normalize().toUri().toString();
        if (!location.endsWith("/")) {
            location += "/";
        }
        registry.addResourceHandler("/uploads/**").addResourceLocations(location);
    }
}