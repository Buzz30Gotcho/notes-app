package com.example.notes.auth;

import java.io.IOException;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Lit le JWT du header "Authorization: Bearer ..." et, s'il est valide,
 * déclare l'utilisateur comme connecté pour la suite de la requête.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        // 1) Chercher le header
        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7); // on enlève "Bearer "
            try {
                // 2) Vérifier le token (signature + expiration) et lire l'id
                String userId = jwtService.extractUserId(token);

                // 3) Dire à Spring Security : "cet utilisateur est connecté"
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(userId,
                        null, List.of());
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