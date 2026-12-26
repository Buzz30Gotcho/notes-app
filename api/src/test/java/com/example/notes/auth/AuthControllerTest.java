package com.example.notes.auth;

import static com.example.notes.CsrfTestUtils.xsrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Tests des endpoints POST /auth/register et POST /auth/login, un cas par code de réponse du contrat.
 * + les règles de sécurité du cookie JWT (HttpOnly, Secure, SameSite) et du CSRF.
 * NB : MockMvc ne tient pas compte du context-path /api, les chemins testés sont donc /auth/register et /auth/login.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void register_returns201_withCookieAndUser() throws Exception {
        String body =
                """
                {
                  "displayName": "Camille",
                  "email": "camille.ok@example.com",
                  "password": "motdepasse123"
                }
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                // Le JWT est dans un cookie HttpOnly, plus dans le corps de la réponse
                .andExpect(jsonPath("$.accessToken").doesNotExist())
                .andExpect(cookie().exists(AuthCookieService.COOKIE_NAME))
                .andExpect(jsonPath("$.user.id").isNotEmpty())
                .andExpect(jsonPath("$.user.displayName").value("Camille"))
                .andExpect(jsonPath("$.user.email").value("camille.ok@example.com"));
    }

    @Test
    void register_returns201_withoutDisplayName() throws Exception {
        // displayName est facultatif : on peut s'inscrire sans donner de nom.
        String body =
                """
                {
                  "email": "anonyme@example.com",
                  "password": "motdepasse123"
                }
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.email").value("anonyme@example.com"))
                .andExpect(jsonPath("$.user.displayName").doesNotExist());
    }

    @Test
    void register_returns400_whenEmailInvalid() throws Exception {
        String body =
                """
                {
                  "displayName": "Camille",
                  "email": "pas-un-email",
                  "password": "motdepasse123"
                }
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void register_returns400_whenPasswordTooShort() throws Exception {
        String body =
                """
                {
                  "displayName": "Camille",
                  "email": "short.pwd@example.com",
                  "password": "123"
                }
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_returns409_whenEmailAlreadyUsed() throws Exception {
        String body =
                """
                {
                  "displayName": "Camille",
                  "email": "duplicate@example.com",
                  "password": "motdepasse123"
                }
                """;

        // 1er appel : compte créé
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        // 2e appel avec le même e-mail : conflit
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void login_returns200_withCookieAndUser() throws Exception {
        String body =
                """
                {
                  "email": "login.ok@example.com",
                  "password": "motdepasse123"
                }
                """;

        // 1) On crée le compte
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        // 2) On se connecte avec ce compte
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(cookie().exists(AuthCookieService.COOKIE_NAME))
                .andExpect(jsonPath("$.accessToken").doesNotExist())
                .andExpect(jsonPath("$.user.email").value("login.ok@example.com"));
    }

    @Test
    void login_returns401_whenPasswordWrong() throws Exception {
        String registerBody =
                """
                {
                  "email": "wrong.pwd@example.com",
                  "password": "motdepasse123"
                }
                """;
        String loginBody =
                """
                {
                  "email": "wrong.pwd@example.com",
                  "password": "mauvaismdp123"
                }
                """;

        // 1) On crée le compte
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated());

        // 2) On se connecte avec un mauvais mot de passe : refusé
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void login_returns401_whenEmailUnknown() throws Exception {
        // Aucun compte n'est créé avec cet e-mail : la connexion doit être refusée.
        String body =
                """
                {
                  "email": "inconnu@example.com",
                  "password": "motdepasse123"
                }
                """;

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void login_returns400_whenEmailInvalid() throws Exception {
        String body =
                """
                {
                  "email": "pas-un-email",
                  "password": "motdepasse123"
                }
                """;

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    // ---------- Cookie JWT et CSRF ----------

    /** Inscrit un utilisateur et renvoie son cookie JWT. */
    private Cookie registerAndGetCookie(String email) throws Exception {
        return mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                        { "email": "%s", "password": "motdepasse123" }
                        """
                                        .formatted(email)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getCookie(AuthCookieService.COOKIE_NAME);
    }

    @Test
    void register_setsSecureCookieAttributes() throws Exception {
        mockMvc.perform(
                        post("/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                        { "email": "cookie.attrs@example.com", "password": "motdepasse123" }
                        """))
                .andExpect(status().isCreated())
                // HttpOnly : le JavaScript ne peut pas lire le cookie (protection XSS)
                .andExpect(cookie().httpOnly(AuthCookieService.COOKIE_NAME, true))
                // Secure : envoyé uniquement en HTTPS
                .andExpect(cookie().secure(AuthCookieService.COOKIE_NAME, true))
                // SameSite=Lax : pas envoyé sur les POST venant d'un autre site
                .andExpect(cookie().sameSite(AuthCookieService.COOKIE_NAME, "Lax"))
                .andExpect(cookie().path(AuthCookieService.COOKIE_NAME, "/"))
                .andExpect(cookie().maxAge(AuthCookieService.COOKIE_NAME, 60 * 60));
    }

    @Test
    void login_setsBothJwtAndXsrfCookies() throws Exception {
        // Régression : le cookie JWT ne doit pas écraser le cookie XSRF-TOKEN
        String body =
                """
                { "email": "both.cookies@example.com", "password": "motdepasse123" }
                """;
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(cookie().exists(AuthCookieService.COOKIE_NAME))
                .andExpect(cookie().exists("XSRF-TOKEN"));
    }

    @Test
    void authenticatedGet_setsReadableXsrfCookie() throws Exception {
        Cookie jwt = registerAndGetCookie("xsrf.cookie@example.com");

        mockMvc.perform(get("/users/me").cookie(jwt))
                .andExpect(status().isOk())
                .andExpect(cookie().exists("XSRF-TOKEN"))
                // Lisible par le front (sinon il ne peut pas le recopier dans le header)
                .andExpect(cookie().httpOnly("XSRF-TOKEN", false));
    }

    @Test
    void authenticatedRequests_doNotDeleteXsrfCookie() throws Exception {
        // Régression : Spring effaçait le cookie XSRF-TOKEN après chaque requête authentifiée,
        // le POST suivant du front partait alors sans jeton (403).
        Cookie jwt = registerAndGetCookie("xsrf.keep@example.com");
        Cookie xsrf = new Cookie("XSRF-TOKEN", "jeton-stable");

        mockMvc.perform(get("/categories").cookie(jwt, xsrf))
                .andExpect(status().isOk())
                .andExpect(cookie().doesNotExist("XSRF-TOKEN"));

        // Le même jeton fonctionne encore pour plusieurs POST de suite
        for (String name : new String[] {"Danse", "Lecture"}) {
            mockMvc.perform(post("/categories")
                            .cookie(jwt, xsrf)
                            .header("X-XSRF-TOKEN", "jeton-stable")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{ \"name\": \"%s\" }".formatted(name)))
                    .andExpect(status().isCreated())
                    .andExpect(cookie().doesNotExist("XSRF-TOKEN"));
        }
    }

    @Test
    void post_returns403_withoutCsrfToken() throws Exception {
        Cookie jwt = registerAndGetCookie("csrf.missing@example.com");

        // Le cookie JWT seul ne suffit pas : c'est exactement ce qu'enverrait un site malveillant
        mockMvc.perform(post("/categories")
                        .cookie(jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        { "name": "Piège" }
                        """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void post_returns403_withWrongCsrfToken() throws Exception {
        Cookie jwt = registerAndGetCookie("csrf.wrong@example.com");

        mockMvc.perform(post("/categories")
                        .cookie(jwt, new Cookie("XSRF-TOKEN", "valeur-du-cookie"))
                        .header("X-XSRF-TOKEN", "autre-valeur")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        { "name": "Piège" }
                        """))
                .andExpect(status().isForbidden());
    }

    @Test
    void post_returns201_withMatchingCsrfCookieAndHeader() throws Exception {
        Cookie jwt = registerAndGetCookie("csrf.ok@example.com");

        // Double submit : même valeur dans le cookie XSRF-TOKEN et dans le header X-XSRF-TOKEN
        mockMvc.perform(post("/categories")
                        .cookie(jwt, new Cookie("XSRF-TOKEN", "jeton-123"))
                        .header("X-XSRF-TOKEN", "jeton-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        { "name": "Sport" }
                        """))
                .andExpect(status().isCreated());
    }

    @Test
    void logout_returns204_andClearsCookie() throws Exception {
        Cookie jwt = registerAndGetCookie("logout@example.com");

        mockMvc.perform(post("/auth/logout").cookie(jwt).with(xsrf()))
                .andExpect(status().isNoContent())
                .andExpect(cookie().maxAge(AuthCookieService.COOKIE_NAME, 0))
                .andExpect(cookie().value(AuthCookieService.COOKIE_NAME, ""));
    }

    @Test
    void logout_returns403_withoutCsrfToken() throws Exception {
        // Sinon un site malveillant pourrait déconnecter l'utilisateur à son insu
        mockMvc.perform(post("/auth/logout")).andExpect(status().isForbidden());
    }
}
