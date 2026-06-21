package com.reckless.bank.recklessbank.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * The React dev server runs on a different port (3000) than Spring Boot
 * (8080), so without this, browsers block the requests as cross-origin.
 * Scoped to /api/** only, and to the known local dev origin - not a
 * wildcard "allow everything", which would be sloppy even for a take-home.
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins("http://localhost:3000")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*");
    }
}
