package com.example.notes.config;

import com.example.notes.auth.JwtAuthenticationFilter;
import com.example.notes.auth.JwtService;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.session.NullAuthenticatedSessionStrategy;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

/**
 * Règles de sécurité de l'API.
 *
 * <p>Authentification : le JWT est stocké dans un cookie {@code access_token}
 * HttpOnly (inaccessible au JavaScript, donc protégé contre le vol par XSS).
 *
 * <p>CSRF : comme le navigateur envoie ce cookie automatiquement, un site
 * malveillant pourrait déclencher des requêtes à la place de l'utilisateur.
 * On utilise donc le pattern « double submit cookie » : l'API pose un cookie
 * {@code XSRF-TOKEN} lisible par le front, qui doit le renvoyer dans le header
 * {@code X-XSRF-TOKEN} pour toute requête qui modifie des données
 * (POST/PUT/PATCH/DELETE). Un autre site ne peut pas lire ce cookie (SOP),
 * il ne peut donc pas fabriquer le header.
 */
@Configuration
public class SecurityConfig {

    /** Pages de la documentation (Swagger UI) et contrat OpenAPI. */
    static final String[] DOCS_PATHS = {"/docs", "/docs/**", "/swagger-ui/**", "/v3/api-docs/**", "/openapi.yaml"};

    /**
     * Documentation de l'API (Swagger UI), lue avant la chaîne principale.
     * Pages publiques en lecture seule. La CSP de l'API ("default-src 'none'") bloquerait
     * Swagger UI : on autorise ici uniquement NOS propres scripts, styles et images
     * (toujours aucun script externe ni inline, pas d'iframe).
     */
    @Bean
    @Order(1)
    public SecurityFilterChain docsSecurityFilterChain(HttpSecurity http) throws Exception {
        http.securityMatcher(DOCS_PATHS)
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .csrf(csrf -> csrf.disable()) // pages en lecture seule (GET uniquement)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(headers -> headers.contentSecurityPolicy(csp ->
                        csp.policyDirectives("default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; "
                                + "img-src 'self' data:; connect-src 'self'; object-src 'none'; "
                                + "base-uri 'self'; form-action 'self'; frame-ancestors 'none'")));
        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService) throws Exception {
        // Cookie XSRF-TOKEN lisible en JS (HttpOnly=false) pour que le front puisse le recopier
        CookieCsrfTokenRepository csrfRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfRepository.setCookieCustomizer(cookie -> cookie.path("/").sameSite("Lax"));

        http
                // Utilise la config CORS de CorsConfig (autorise le front localhost:4200 + cookies)
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.csrfTokenRepository(csrfRepository)
                        // Handler "simple" : le header doit contenir exactement la valeur du cookie
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                        // Register / login : l'utilisateur n'a pas encore de session à détourner
                        .ignoringRequestMatchers("/auth/register", "/auth/login")
                        // Par défaut, Spring change (efface) le jeton CSRF à chaque "nouvelle
                        // authentification". Sans session, notre filtre JWT authentifie à CHAQUE
                        // requête : le cookie XSRF-TOKEN serait effacé après chaque appel.
                        .sessionAuthenticationStrategy(new NullAuthenticatedSessionStrategy()))
                // Force l'envoi du cookie XSRF-TOKEN dès la première réponse
                .addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class)
                // Pas de session côté serveur : chaque requête apporte son cookie JWT
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Qui a le droit d'accéder à quoi
                .authorizeHttpRequests(auth -> auth.requestMatchers("/auth/**", "/hello")
                        .permitAll() // public
                        // Page d'erreur interne de Spring : sans ça, une erreur 500 serait
                        // masquée en 401 (la redirection vers /error serait bloquée).
                        .requestMatchers("/error")
                        .permitAll()
                        .anyRequest()
                        .authenticated()) // tout le reste : cookie JWT obligatoire
                .exceptionHandling(ex -> ex
                        // Pas de cookie ou JWT invalide sur une route protégée -> 401 + JSON (contrat)
                        .authenticationEntryPoint((request, response, authException) ->
                                writeError(response, 401, "Authentification requise"))
                        // Jeton CSRF absent ou faux -> 403 + JSON
                        .accessDeniedHandler((request, response, accessDeniedException) ->
                                writeError(response, 403, "Requête refusée : jeton CSRF manquant ou invalide")))
                // CSP : l'API ne renvoie que du JSON, elle n'a donc besoin de charger AUCUNE ressource
                // (ni script, ni style, ni image) et ne doit jamais être affichée dans une iframe.
                .headers(headers -> headers.contentSecurityPolicy(
                        csp -> csp.policyDirectives("default-src 'none'; frame-ancestors 'none'")))
                .addFilterBefore(new JwtAuthenticationFilter(jwtService), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    private static void writeError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"message\":\"" + message + "\"}");
    }
}
