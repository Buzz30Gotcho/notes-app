package com.example.notes;

import jakarta.servlet.http.Cookie;
import java.util.Arrays;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Aide pour les tests : ajoute un jeton CSRF valide à une requête, exactement comme
 * le fait le front (double submit cookie) : même valeur dans le cookie XSRF-TOKEN
 * et dans le header X-XSRF-TOKEN.
 *
 * <p>NB : on n'utilise pas csrf() de spring-security-test : il remplace durablement
 * le dépôt de jetons du filtre CSRF, ce qui fausse les tests suivants
 * (le cookie XSRF-TOKEN n'est plus posé).
 */
public final class CsrfTestUtils {

    private static final String TOKEN = "jeton-csrf-de-test";

    private CsrfTestUtils() {}

    public static RequestPostProcessor xsrf() {
        return request -> {
            Cookie[] existing = request.getCookies() == null ? new Cookie[0] : request.getCookies();
            Cookie[] cookies = Arrays.copyOf(existing, existing.length + 1);
            cookies[existing.length] = new Cookie("XSRF-TOKEN", TOKEN);
            request.setCookies(cookies);
            request.addHeader("X-XSRF-TOKEN", TOKEN);
            return request;
        };
    }
}
