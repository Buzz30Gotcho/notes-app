package com.example.notes.auth;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * Fabrique le cookie qui transporte le JWT entre le navigateur et l'API.
 *
 * Attributs (voir le cours "SOP, CORS et CSP") :
 * - HttpOnly : le JavaScript de la page ne peut PAS lire le jeton -> un script injecté (XSS)
 *   ne peut pas le voler ;
 * - Secure   : envoyé uniquement en HTTPS (les navigateurs tolèrent http://localhost en dev) ;
 * - SameSite=Lax : pas envoyé sur les requêtes POST/PATCH/DELETE venant d'un autre site (anti-CSRF) ;
 * - Path=/   : envoyé à toutes les routes de l'API ;
 * - Max-Age  : même durée de vie que le JWT.
 */
@Component
public class AuthCookieService {

    /** Nom du cookie, aussi lu par JwtAuthenticationFilter. */
    public static final String COOKIE_NAME = "access_token";

    private final boolean secure;
    private final Duration maxAge;

    public AuthCookieService(
            @Value("${app.auth-cookie.secure:true}") boolean secure,
            @Value("${jwt.expiration-minutes}") long expirationMinutes) {
        this.secure = secure;
        this.maxAge = Duration.ofMinutes(expirationMinutes);
    }

    /** Cookie déposé à l'inscription et à la connexion. */
    public ResponseCookie create(String jwt) {
        return base(jwt).maxAge(maxAge).build();
    }

    /** Cookie vide expiré immédiatement : le navigateur le supprime (déconnexion). */
    public ResponseCookie clear() {
        return base("").maxAge(0).build();
    }

    private ResponseCookie.ResponseCookieBuilder base(String value) {
        return ResponseCookie.from(COOKIE_NAME, value)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/");
    }
}
