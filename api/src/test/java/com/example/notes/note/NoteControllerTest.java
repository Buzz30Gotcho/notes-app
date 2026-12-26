package com.example.notes.note;

import static com.example.notes.CsrfTestUtils.xsrf;
import static org.hamcrest.Matchers.hasSize;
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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Tests des endpoints /notes (routes protégées par JWT).
 * Chaque test inscrit son propre utilisateur (e-mail unique) pour ne pas dépendre des autres.
 */
@SpringBootTest
@AutoConfigureMockMvc
class NoteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    // ---------- Outils ----------

    /** Inscrit un utilisateur et renvoie son cookie JWT (access_token). */
    private Cookie registerAndGetToken(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                        { "email": "%s", "password": "motdepasse123" }
                        """
                                        .formatted(email)))
                .andExpect(status().isCreated())
                .andReturn();
        return result.getResponse().getCookie(AuthCookieService.COOKIE_NAME);
    }

    /** POST /notes avec un token et un corps JSON. */
    private ResultActions postNote(Cookie token, String body) throws Exception {
        return mockMvc.perform(post("/notes")
                .with(xsrf())
                .cookie(token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    /** Crée une note et renvoie son id. */
    private String createNote(Cookie token, String body) throws Exception {
        String response = postNote(token, body)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    /** Crée une catégorie et renvoie son id. */
    private String createCategory(Cookie token, String name) throws Exception {
        String response = mockMvc.perform(post("/categories")
                        .with(xsrf())
                        .cookie(token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        { "name": "%s" }
                        """
                                .formatted(name)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    private ResultActions patchNote(Cookie token, String noteId, String body) throws Exception {
        return mockMvc.perform(patch("/notes/" + noteId)
                .with(xsrf())
                .cookie(token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    // ---------- POST /notes ----------

    @Test
    void create_returns201_withDefaults() throws Exception {
        Cookie token = registerAndGetToken("note.create@example.com");

        postNote(
                        token,
                        """
                { "title": "Séance de musculation", "content": "Jambes, 45 minutes." }
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.title").value("Séance de musculation"))
                .andExpect(jsonPath("$.content").value("Jambes, 45 minutes."))
                .andExpect(jsonPath("$.status").value("active")) // statut par défaut
                .andExpect(jsonPath("$.date").doesNotExist())
                .andExpect(jsonPath("$.categoryId").doesNotExist())
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());
    }

    @Test
    void create_returns201_withAllFields() throws Exception {
        Cookie token = registerAndGetToken("note.full@example.com");
        String categoryId = createCategory(token, "Sport");

        postNote(
                        token,
                        """
                { "title": "Footing", "content": "10 km", "date": "2026-10-09",
                  "status": "draft", "categoryId": "%s" }
                """
                                .formatted(categoryId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.date").value("2026-10-09"))
                .andExpect(jsonPath("$.status").value("draft"))
                .andExpect(jsonPath("$.categoryId").value(categoryId));
    }

    @Test
    void create_returns400_whenTitleBlank() throws Exception {
        Cookie token = registerAndGetToken("note.blank@example.com");

        postNote(token, """
                { "title": "  ", "content": "x" }
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void create_returns400_whenContentMissing() throws Exception {
        Cookie token = registerAndGetToken("note.nocontent@example.com");

        postNote(token, """
                { "title": "Titre" }
                """)
                .andExpect(status().isBadRequest());
    }

    @Test
    void create_returns400_whenStatusUnknown() throws Exception {
        Cookie token = registerAndGetToken("note.badstatus@example.com");

        postNote(
                        token,
                        """
                { "title": "Titre", "content": "x", "status": "en-cours" }
                """)
                .andExpect(status().isBadRequest());
    }

    @Test
    void create_returns404_whenCategoryUnknown() throws Exception {
        Cookie token = registerAndGetToken("note.nocat@example.com");

        postNote(
                        token,
                        """
                { "title": "Titre", "content": "x", "categoryId": "00000000-0000-0000-0000-000000000000" }
                """)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void create_returns404_whenCategoryBelongsToAnotherUser() throws Exception {
        Cookie camille = registerAndGetToken("note.cat.camille@example.com");
        Cookie sam = registerAndGetToken("note.cat.sam@example.com");
        String samCategory = createCategory(sam, "Travail");

        // Camille ne peut pas ranger sa note dans la catégorie de Sam.
        postNote(
                        camille,
                        """
                { "title": "Titre", "content": "x", "categoryId": "%s" }
                """
                                .formatted(samCategory))
                .andExpect(status().isNotFound());
    }

    @Test
    void create_returns401_withoutToken() throws Exception {
        mockMvc.perform(
                        post("/notes")
                                .with(xsrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                        { "title": "Titre", "content": "x" }
                        """))
                .andExpect(status().isUnauthorized());
    }

    // ---------- GET /notes ----------

    @Test
    void list_returnsOnlyTheUsersNotes() throws Exception {
        Cookie camille = registerAndGetToken("note.list.camille@example.com");
        Cookie sam = registerAndGetToken("note.list.sam@example.com");
        createNote(camille, """
                { "title": "Note de Camille 1", "content": "x" }
                """);
        createNote(camille, """
                { "title": "Note de Camille 2", "content": "x" }
                """);
        createNote(sam, """
                { "title": "Note de Sam", "content": "x" }
                """);

        mockMvc.perform(get("/notes").cookie(camille))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[?(@.title == 'Note de Sam')]").isEmpty());
    }

    @Test
    void list_filtersByStatusCategoryAndDates() throws Exception {
        Cookie token = registerAndGetToken("note.filter@example.com");
        String sport = createCategory(token, "Sport");
        createNote(
                token,
                """
                { "title": "Footing", "content": "x", "status": "completed",
                  "categoryId": "%s", "date": "2026-03-10" }
                """
                        .formatted(sport));
        createNote(
                token,
                """
                { "title": "Piscine", "content": "x", "categoryId": "%s", "date": "2026-06-15" }
                """
                        .formatted(sport));
        createNote(
                token,
                """
                { "title": "Courses", "content": "x", "date": "2026-06-20" }
                """);

        // Par statut
        mockMvc.perform(get("/notes").param("status", "completed").cookie(token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Footing"));

        // Par catégorie
        mockMvc.perform(get("/notes").param("categoryId", sport).cookie(token)).andExpect(jsonPath("$", hasSize(2)));

        // Par période (bornes incluses)
        mockMvc.perform(get("/notes")
                        .param("from", "2026-06-01")
                        .param("to", "2026-06-15")
                        .cookie(token))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Piscine"));

        // Filtres combinés
        mockMvc.perform(get("/notes")
                        .param("categoryId", sport)
                        .param("status", "active")
                        .cookie(token))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Piscine"));
    }

    @Test
    void list_returns400_whenFiltersInvalid() throws Exception {
        Cookie token = registerAndGetToken("note.badfilter@example.com");

        mockMvc.perform(get("/notes").param("status", "nimporte").cookie(token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(get("/notes").param("from", "pas-une-date").cookie(token))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/notes")
                        .param("from", "2026-12-31")
                        .param("to", "2026-01-01")
                        .cookie(token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void list_returns401_withoutToken() throws Exception {
        mockMvc.perform(get("/notes")).andExpect(status().isUnauthorized());
    }

    // ---------- GET /notes/{id} ----------

    @Test
    void get_returns200_forOwnNote() throws Exception {
        Cookie token = registerAndGetToken("note.get@example.com");
        String noteId = createNote(
                token, """
                { "title": "Lire un livre", "content": "Chapitre 3" }
                """);

        mockMvc.perform(get("/notes/" + noteId).cookie(token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(noteId))
                .andExpect(jsonPath("$.title").value("Lire un livre"));
    }

    @Test
    void get_returns404_forUnknownNote() throws Exception {
        Cookie token = registerAndGetToken("note.get404@example.com");

        mockMvc.perform(get("/notes/00000000-0000-0000-0000-000000000000").cookie(token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void get_returns404_forAnotherUsersNote() throws Exception {
        Cookie camille = registerAndGetToken("note.get.camille@example.com");
        Cookie sam = registerAndGetToken("note.get.sam@example.com");
        String samNote = createNote(sam, """
                { "title": "Secret", "content": "x" }
                """);

        // 404 et pas 403 : on ne révèle même pas que la note existe.
        mockMvc.perform(get("/notes/" + samNote).cookie(camille)).andExpect(status().isNotFound());
    }

    // ---------- PATCH /notes/{id} ----------

    @Test
    void update_changesOnlySentFields() throws Exception {
        Cookie token = registerAndGetToken("note.patch@example.com");
        String noteId = createNote(
                token,
                """
                { "title": "Footing", "content": "10 km", "date": "2026-10-09" }
                """);

        patchNote(token, noteId, """
                { "status": "completed" }
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("completed"))
                // Les champs non envoyés ne bougent pas
                .andExpect(jsonPath("$.title").value("Footing"))
                .andExpect(jsonPath("$.content").value("10 km"))
                .andExpect(jsonPath("$.date").value("2026-10-09"));
    }

    @Test
    void update_canSetAndRemoveCategoryAndDate() throws Exception {
        Cookie token = registerAndGetToken("note.patch.cat@example.com");
        String sport = createCategory(token, "Sport");
        String noteId = createNote(
                token,
                """
                { "title": "Footing", "content": "x", "date": "2026-10-09" }
                """);

        // On range la note dans une catégorie
        patchNote(token, noteId, """
                { "categoryId": "%s" }
                """.formatted(sport))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryId").value(sport))
                .andExpect(jsonPath("$.date").value("2026-10-09"));

        // null envoyé explicitement = on retire la catégorie et la date
        patchNote(token, noteId, """
                { "categoryId": null, "date": null }
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryId").doesNotExist())
                .andExpect(jsonPath("$.date").doesNotExist())
                .andExpect(jsonPath("$.title").value("Footing"));
    }

    @Test
    void update_returns400_whenBodyEmptyOrTitleBlank() throws Exception {
        Cookie token = registerAndGetToken("note.patch400@example.com");
        String noteId = createNote(token, """
                { "title": "Titre", "content": "x" }
                """);

        patchNote(token, noteId, "{}").andExpect(status().isBadRequest());

        patchNote(token, noteId, """
                { "title": "   " }
                """)
                .andExpect(status().isBadRequest());
    }

    @Test
    void update_returns404_forAnotherUsersNote() throws Exception {
        Cookie camille = registerAndGetToken("note.patch.camille@example.com");
        Cookie sam = registerAndGetToken("note.patch.sam@example.com");
        String samNote =
                createNote(sam, """
                { "title": "Note de Sam", "content": "x" }
                """);

        patchNote(camille, samNote, """
                { "title": "Piratée" }
                """)
                .andExpect(status().isNotFound());

        // La note de Sam n'a pas bougé
        mockMvc.perform(get("/notes/" + samNote).cookie(sam))
                .andExpect(jsonPath("$.title").value("Note de Sam"));
    }

    // ---------- DELETE /notes/{id} ----------

    @Test
    void delete_returns204_thenNoteIsGone() throws Exception {
        Cookie token = registerAndGetToken("note.delete@example.com");
        String noteId =
                createNote(token, """
                { "title": "À supprimer", "content": "x" }
                """);

        mockMvc.perform(delete("/notes/" + noteId).with(xsrf()).cookie(token)).andExpect(status().isNoContent());

        mockMvc.perform(get("/notes/" + noteId).cookie(token)).andExpect(status().isNotFound());
    }

    @Test
    void delete_returns404_forAnotherUsersNote() throws Exception {
        Cookie camille = registerAndGetToken("note.delete.camille@example.com");
        Cookie sam = registerAndGetToken("note.delete.sam@example.com");
        String samNote =
                createNote(sam, """
                { "title": "Note de Sam", "content": "x" }
                """);

        mockMvc.perform(delete("/notes/" + samNote).with(xsrf()).cookie(camille))
                .andExpect(status().isNotFound());

        // Toujours là pour Sam
        mockMvc.perform(get("/notes/" + samNote).cookie(sam)).andExpect(status().isOk());
    }
}
