package com.example.notes.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Autorise le front Angular (http://localhost:4200) à appeler l'API en
 * développement. À restreindre/configurer selon l'environnement en production.
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins("http://localhost:4200")
                .allowedMethods("GET", "POST", "PATCH", "DELETE", "PUT", "OPTIONS")
                // Autorise le navigateur à envoyer/recevoir les cookies (JWT + XSRF-TOKEN).
                // Exige une origine précise (pas de "*").
                .allowCredentials(true);
    }
}
