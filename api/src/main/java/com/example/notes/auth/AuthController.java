package com.example.notes.auth;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.notes.auth.dto.AuthResponse;
import com.example.notes.auth.dto.LoginRequest;
import com.example.notes.auth.dto.RegisterRequest;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

/**
 * Endpoints d'authentification (servis sous /api/auth).
 * Le JWT est renvoyé dans un cookie HttpOnly (en-tête Set-Cookie), jamais dans le JSON.
 *
 * <p>NB : on AJOUTE le cookie à la réponse (addHeader) au lieu de passer par
 * ResponseEntity.header(SET_COOKIE, ...) : ce dernier REMPLACE les Set-Cookie déjà
 * posés, et ferait disparaître le cookie XSRF-TOKEN ajouté par Spring Security.
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthCookieService authCookieService;

    public AuthController(AuthService authService, AuthCookieService authCookieService) {
        this.authService = authService;
        this.authCookieService = authCookieService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request, HttpServletResponse response) {
        AuthResult result = authService.register(request);
        addCookie(response, authCookieService.create(result.token()));
        return new AuthResponse(result.user());
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        AuthResult result = authService.login(request);
        addCookie(response, authCookieService.create(result.token()));
        return new AuthResponse(result.user());
    }

    /**
     * Déconnexion : le front ne peut pas effacer un cookie HttpOnly lui-même,
     * c'est donc le back qui demande au navigateur de le supprimer (Max-Age=0).
     */
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletResponse response) {
        addCookie(response, authCookieService.clear());
    }

    private static void addCookie(HttpServletResponse response, ResponseCookie cookie) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
