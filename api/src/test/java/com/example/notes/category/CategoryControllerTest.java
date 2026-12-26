package com.example.notes.category;

import static com.example.notes.CsrfTestUtils.xsrf;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

/**
 * Tests des endpoints /categories (GET, POST, PUT, DELETE) (routes protégées par JWT).
 * Chaque test inscrit son propre utilisateur (e-mail unique) pour ne pas dépendre des autres.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    /** Inscrit un utilisateur et renvoie son cookie JWT (access_token). */
    private Cookie registerAndGetToken(String email) throws Exception {
        String body =
                """
                {
                  "email": "%s",
                  "password": "motdepasse123"
                }
                """
                        .formatted(email);

        MvcResult result = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        return result.getResponse().getCookie(AuthCookieService.COOKIE_NAME);
    }

    /** Crée une catégorie avec le token donné, vérifie le 201 et renvoie son id. */
    private String createCategory(Cookie token, String body) throws Exception {
        String response = mockMvc.perform(post("/categories")
                        .with(xsrf())
                        .cookie(token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    /** Crée une note rangée dans la catégorie donnée et renvoie son id. */
    private String createNoteInCategory(Cookie token, String categoryId) throws Exception {
        String response = mockMvc.perform(post("/notes")
                        .with(xsrf())
                        .cookie(token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                        { "title": "Match", "content": "Samedi", "categoryId": "%s" }
                        """
                                        .formatted(categoryId)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    @Test
    void create_returns201_withColor() throws Exception {
        Cookie token = registerAndGetToken("cat.create@example.com");

        mockMvc.perform(
                        post("/categories")
                                .with(xsrf())
                                .cookie(token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                        { "name": "Sport", "color": "#22C55E" }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.name").value("Sport"))
                .andExpect(jsonPath("$.color").value("#22C55E"));
    }

    @Test
    void create_returns201_withoutColor() throws Exception {
        // La couleur est facultative dans le contrat.
        Cookie token = registerAndGetToken("cat.nocolor@example.com");

        mockMvc.perform(post("/categories")
                        .with(xsrf())
                        .cookie(token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        { "name": "Courses" }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Courses"))
                .andExpect(jsonPath("$.color").doesNotExist());
    }

    @Test
    void create_returns400_whenNameBlank() throws Exception {
        Cookie token = registerAndGetToken("cat.blank@example.com");

        mockMvc.perform(post("/categories")
                        .with(xsrf())
                        .cookie(token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        { "name": "   " }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void create_returns400_whenColorNotInPalette() throws Exception {
        Cookie token = registerAndGetToken("cat.badcolor@example.com");

        mockMvc.perform(
                        post("/categories")
                                .with(xsrf())
                                .cookie(token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                        { "name": "Travail", "color": "#123456" }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void create_returns401_withoutToken() throws Exception {
        mockMvc.perform(post("/categories")
                        .with(xsrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        { "name": "Sport" }
                        """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void list_returns200_withOnlyTheUsersCategories() throws Exception {
        Cookie camille = registerAndGetToken("cat.camille@example.com");
        Cookie sam = registerAndGetToken("cat.sam@example.com");

        createCategory(camille, """
                { "name": "Sport", "color": "#22C55E" }
                """);
        createCategory(camille, """
                { "name": "Courses" }
                """);
        createCategory(sam, """
                { "name": "Travail" }
                """);

        // Camille ne voit que ses 2 catégories, jamais celle de Sam.
        mockMvc.perform(get("/categories").cookie(camille))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[?(@.name == 'Travail')]").isEmpty());

        // Et Sam ne voit que la sienne.
        mockMvc.perform(get("/categories").cookie(sam))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Travail"));
    }

    @Test
    void list_returns200_withEmptyList_forNewUser() throws Exception {
        Cookie token = registerAndGetToken("cat.empty@example.com");

        mockMvc.perform(get("/categories").cookie(token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void list_returns401_withoutToken() throws Exception {
        mockMvc.perform(get("/categories"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    // ---------- PUT /categories/{id} ----------

    @Test
    void update_returns200_andChangesNameAndColor() throws Exception {
        Cookie token = registerAndGetToken("cat.update@example.com");
        String id =
                createCategory(token, """
                { "name": "Sport", "color": "#22C55E" }
                """);

        mockMvc.perform(
                        put("/categories/" + id)
                                .with(xsrf())
                                .cookie(token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                        { "name": "  Danse  ", "color": "#8B5CF6" }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Danse"))
                .andExpect(jsonPath("$.color").value("#8B5CF6"));

        // La modification est bien enregistrée.
        mockMvc.perform(get("/categories").cookie(token))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Danse"));
    }

    @Test
    void update_removesColor_whenColorAbsent() throws Exception {
        Cookie token = registerAndGetToken("cat.update.nocolor@example.com");
        String id =
                createCategory(token, """
                { "name": "Sport", "color": "#22C55E" }
                """);

        mockMvc.perform(put("/categories/" + id)
                        .with(xsrf())
                        .cookie(token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        { "name": "Sport" }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.color").doesNotExist());
    }

    @Test
    void update_returns400_whenNameBlank() throws Exception {
        Cookie token = registerAndGetToken("cat.update.blank@example.com");
        String id = createCategory(token, """
                { "name": "Sport" }
                """);

        mockMvc.perform(put("/categories/" + id)
                        .with(xsrf())
                        .cookie(token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        { "name": "  " }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void update_returns404_forAnotherUsersCategory() throws Exception {
        Cookie camille = registerAndGetToken("cat.update.camille@example.com");
        Cookie sam = registerAndGetToken("cat.update.sam@example.com");
        String camillesCategory = createCategory(camille, """
                { "name": "Sport" }
                """);

        // Sam ne peut pas renommer la catégorie de Camille : pour lui, elle n'existe pas.
        mockMvc.perform(put("/categories/" + camillesCategory)
                        .with(xsrf())
                        .cookie(sam)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        { "name": "Piraté" }
                        """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Catégorie introuvable"));

        mockMvc.perform(get("/categories").cookie(camille))
                .andExpect(jsonPath("$[0].name").value("Sport"));
    }

    @Test
    void update_returns403_withoutCsrfToken() throws Exception {
        Cookie token = registerAndGetToken("cat.update.csrf@example.com");
        String id = createCategory(token, """
                { "name": "Sport" }
                """);

        mockMvc.perform(put("/categories/" + id)
                        .cookie(token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        { "name": "Danse" }
                        """))
                .andExpect(status().isForbidden());
    }

    // ---------- DELETE /categories/{id} ----------

    @Test
    void delete_returns204_andKeepsNotesWithoutCategory() throws Exception {
        Cookie token = registerAndGetToken("cat.delete@example.com");
        String categoryId = createCategory(token, """
                { "name": "Sport" }
                """);
        String noteId = createNoteInCategory(token, categoryId);

        mockMvc.perform(delete("/categories/" + categoryId).with(xsrf()).cookie(token))
                .andExpect(status().isNoContent());

        // La catégorie a disparu...
        mockMvc.perform(get("/categories").cookie(token)).andExpect(jsonPath("$", hasSize(0)));
        // ... mais la note est toujours là, sans catégorie.
        mockMvc.perform(get("/notes/" + noteId).cookie(token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Match"))
                .andExpect(jsonPath("$.categoryId").doesNotExist());
    }

    @Test
    void delete_returns404_forAnotherUsersCategory() throws Exception {
        Cookie camille = registerAndGetToken("cat.delete.camille@example.com");
        Cookie sam = registerAndGetToken("cat.delete.sam@example.com");
        String camillesCategory = createCategory(camille, """
                { "name": "Sport" }
                """);

        mockMvc.perform(delete("/categories/" + camillesCategory).with(xsrf()).cookie(sam))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/categories").cookie(camille)).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void delete_returns404_whenCategoryDoesNotExist() throws Exception {
        Cookie token = registerAndGetToken("cat.delete.unknown@example.com");

        mockMvc.perform(delete("/categories/00000000-0000-0000-0000-000000000000")
                        .with(xsrf())
                        .cookie(token))
                .andExpect(status().isNotFound());
    }

    @Test
    void delete_returns401_withoutToken() throws Exception {
        mockMvc.perform(delete("/categories/00000000-0000-0000-0000-000000000000")
                        .with(xsrf()))
                .andExpect(status().isUnauthorized());
    }
}
