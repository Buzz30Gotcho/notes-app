package com.example.notes.auth;

import java.io.IOException;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.WebUtils;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Lit le JWT du cookie "access_token" (envoyé automatiquement par le navigateur) et,
 * s'il est valide, déclare l'utilisateur comme connecté pour la suite de la requête.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        // 1) Chercher le cookie
        Cookie cookie = WebUtils.getCookie(request, AuthCookieService.COOKIE_NAME);

        if (cookie != null && !cookie.getValue().isBlank()) {
            try {
                // 2) Vérifier le token (signature + expiration) et lire l'id
                String userId = jwtService.extractUserId(cookie.getValue());

                // 3) Dire à Spring Security : "cet utilisateur est connecté"
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(userId, null, List.of());
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (JwtException | IllegalArgumentException e) {
                // Token invalide ou expiré : on ne connecte personne.
                // Le vigile renverra 401 si la route est protégée.
            }
        }

        // On passe toujours la main à la suite (vigile puis contrôleur)
        filterChain.doFilter(request, response);
    }
}
