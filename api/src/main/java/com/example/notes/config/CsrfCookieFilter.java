package com.example.notes.config;

import java.io.IOException;

import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Spring Security ne crée le jeton CSRF que si quelqu'un le demande ("chargement paresseux").
 * Ce filtre le demande à chaque requête : le cookie XSRF-TOKEN est ainsi toujours déposé,
 * et le front peut le recopier dans l'en-tête X-XSRF-TOKEN de ses requêtes de modification.
 */
public class CsrfCookieFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        CsrfToken csrfToken = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
        if (csrfToken != null) {
            csrfToken.getToken(); // force la création du cookie
        }
        filterChain.doFilter(request, response);
    }
}
