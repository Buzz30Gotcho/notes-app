package com.example.notes.security;

import static com.example.notes.CsrfTestUtils.xsrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.notes.auth.AuthCookieService;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Protection CSRF (double submit cookie).
 *
 * <p>Scénario d'attaque : l'utilisateur est connecté (cookie access_token dans son navigateur)
 * et visite un site malveillant qui envoie une requête vers notre API. Le navigateur joint
 * automatiquement les cookies, mais le site malveillant ne peut pas LIRE le cookie XSRF-TOKEN
 * (Same-Origin Policy) : il ne peut donc pas fournir le header X-XSRF-TOKEN.
 *
 * <p>On vérifie pour CHAQUE route qui modifie des données que :
 * <ul>
 *   <li>sans jeton, avec un faux jeton, ou avec le cookie seul -> 403 ;</li>
 *   <li>après un refus, la donnée n'a PAS été modifiée ;</li>
 *   <li>avec le bon jeton (cookie = header) -> la requête passe ;</li>
 *   <li>les lectures (GET) ne demandent pas de jeton.</li>
 * </ul>
 */
@SpringBootTest
@AutoConfigureMockMvc
class CsrfProtectionTest {

    private static final String XSRF_COOKIE = "XSRF-TOKEN";
    private static final String XSRF_HEADER = "X-XSRF-TOKEN";

    @Autowired
    private MockMvc mockMvc;

    // ---------- Outils ----------

    private Cookie register(String email) throws Exception {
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

    /** Crée une note (avec un jeton CSRF valide) et renvoie son id. */
    private String createNote(Cookie jwt, String title) throws Exception {
        String body = mockMvc.perform(post("/notes")
                        .with(xsrf())
                        .cookie(jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                        { "title": "%s", "content": "contenu" }
                        """
                                        .formatted(title)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private String noteTitle(Cookie jwt, String noteId) throws Exception {
        String body = mockMvc.perform(get("/notes/" + noteId).cookie(jwt))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.title");
    }

    // ---------- Requêtes refusées ----------

    @Test
    void createCategory_returns403_withoutCsrfToken() throws Exception {
        Cookie jwt = register("csrfprotect.cat@example.com");

        mockMvc.perform(post("/categories")
                        .cookie(jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        { "name": "Piège" }
                        """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Requête refusée : jeton CSRF manquant ou invalide"));

        // Rien n'a été créé
        mockMvc.perform(get("/categories").cookie(jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void createNote_returns403_withoutCsrfToken() throws Exception {
        Cookie jwt = register("csrfprotect.note@example.com");

        mockMvc.perform(
                        post("/notes")
                                .cookie(jwt)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                        { "title": "Piège", "content": "x" }
                        """))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/notes").cookie(jwt))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void updateNote_returns403_withoutCsrfToken_andNoteIsUnchanged() throws Exception {
        Cookie jwt = register("csrfprotect.patch@example.com");
        String noteId = createNote(jwt, "Titre original");

        mockMvc.perform(
                        patch("/notes/" + noteId)
                                .cookie(jwt)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                        { "title": "Modifié par un attaquant" }
                        """))
                .andExpect(status().isForbidden());

        org.junit.jupiter.api.Assertions.assertEquals("Titre original", noteTitle(jwt, noteId));
    }

    @Test
    void deleteNote_returns403_withoutCsrfToken_andNoteStillExists() throws Exception {
        Cookie jwt = register("csrfprotect.delete@example.com");
        String noteId = createNote(jwt, "À garder");

        mockMvc.perform(delete("/notes/" + noteId).cookie(jwt)).andExpect(status().isForbidden());

        mockMvc.perform(get("/notes/" + noteId).cookie(jwt)).andExpect(status().isOk());
    }

    @Test
    void logout_returns403_withoutCsrfToken() throws Exception {
        // Sinon un site malveillant pourrait déconnecter l'utilisateur à son insu
        Cookie jwt = register("csrfprotect.logout@example.com");

        mockMvc.perform(post("/auth/logout").cookie(jwt)).andExpect(status().isForbidden());
    }

    @Test
    void returns403_whenHeaderDoesNotMatchCookie() throws Exception {
        Cookie jwt = register("csrfprotect.wrong@example.com");
        String noteId = createNote(jwt, "À garder");

        mockMvc.perform(delete("/notes/" + noteId)
                        .cookie(jwt, new Cookie(XSRF_COOKIE, "vrai-jeton"))
                        .header(XSRF_HEADER, "jeton-invente"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/notes/" + noteId).cookie(jwt)).andExpect(status().isOk());
    }

    @Test
    void returns403_withCookieOnly_likeARealCsrfAttack() throws Exception {
        // Exactement ce que produit une attaque : le navigateur envoie TOUS les cookies
        // (JWT + XSRF-TOKEN), mais le site pirate ne peut pas écrire le header.
        Cookie jwt = register("csrfprotect.attack@example.com");
        String noteId = createNote(jwt, "À garder");

        mockMvc.perform(delete("/notes/" + noteId).cookie(jwt, new Cookie(XSRF_COOKIE, "jeton-123")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/notes/" + noteId).cookie(jwt)).andExpect(status().isOk());
    }

    @Test
    void returns403_withHeaderOnly_withoutCookie() throws Exception {
        Cookie jwt = register("csrfprotect.header@example.com");

        mockMvc.perform(
                        post("/notes")
                                .cookie(jwt)
                                .header(XSRF_HEADER, "jeton-123")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                        { "title": "Piège", "content": "x" }
                        """))
                .andExpect(status().isForbidden());
    }

    // ---------- Requêtes acceptées ----------

    @Test
    void mutatingRequests_succeed_withMatchingCookieAndHeader() throws Exception {
        Cookie jwt = register("csrfprotect.ok@example.com");
        Cookie xsrfCookie = new Cookie(XSRF_COOKIE, "jeton-123");

        String body = mockMvc.perform(
                        post("/notes")
                                .cookie(jwt, xsrfCookie)
                                .header(XSRF_HEADER, "jeton-123")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                        { "title": "Légitime", "content": "x" }
                        """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String noteId = JsonPath.read(body, "$.id");

        mockMvc.perform(patch("/notes/" + noteId)
                        .cookie(jwt, xsrfCookie)
                        .header(XSRF_HEADER, "jeton-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        { "status": "completed" }
                        """))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/notes/" + noteId).cookie(jwt, xsrfCookie).header(XSRF_HEADER, "jeton-123"))
                .andExpect(status().isNoContent());
    }

    @Test
    void readRequests_doNotNeedCsrfToken() throws Exception {
        // GET ne modifie rien : pas de jeton demandé
        Cookie jwt = register("csrfprotect.get@example.com");

        mockMvc.perform(get("/notes").cookie(jwt)).andExpect(status().isOk());
        mockMvc.perform(get("/categories").cookie(jwt)).andExpect(status().isOk());
        mockMvc.perform(get("/users/me").cookie(jwt)).andExpect(status().isOk());
    }
}
