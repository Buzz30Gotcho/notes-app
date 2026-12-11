package com.example.notes.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.example.notes.auth.JwtAuthenticationFilter;
import com.example.notes.auth.JwtService;

/**
 * Règles de sécurité de l'API : quelles routes sont publiques, lesquelles
 * demandent un JWT.
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService) throws Exception {
        http
                // Utilise la config CORS de CorsConfig (autorise le front localhost:4200)
                .cors(Customizer.withDefaults())
                // CSRF désactivé : le JWT est envoyé dans un header, pas dans un cookie
                .csrf(csrf -> csrf.disable())
                // Pas de session côté serveur : chaque requête apporte son token
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Qui a le droit d'accéder à quoi
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/auth/**", "/hello").permitAll() // public
                        // Page d'erreur interne de Spring : sans ça, une erreur 500 serait
                        // masquée en 401 (la redirection vers /error serait bloquée).
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated()) // tout le reste : token obligatoire
                // Pas de token ou token invalide sur une route protégée -> 401 + JSON (contrat)
                .exceptionHandling(ex -> ex.authenticationEntryPoint((request, response, authException) -> {
                    response.setStatus(401);
                    response.setContentType("application/json");
                    response.setCharacterEncoding("UTF-8");
                    response.getWriter().write("{\"message\":\"Authentification requise\"}");
                }))
                // CSP : l'API ne renvoie que du JSON, elle n'a donc besoin de charger AUCUNE ressource
                // (ni script, ni style, ni image) et ne doit jamais être affichée dans une iframe.
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp
                                .policyDirectives("default-src 'none'; frame-ancestors 'none'")))
                .addFilterBefore(new JwtAuthenticationFilter(jwtService),
                        UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}