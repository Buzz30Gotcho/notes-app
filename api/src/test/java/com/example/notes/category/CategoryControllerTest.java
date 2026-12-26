package com.example.notes.category;

import static com.example.notes.CsrfTestUtils.xsrf;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.notes.auth.AuthCookieService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Tests des endpoints GET et POST /categories (routes protégées par JWT).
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

    /** Crée une catégorie avec le token donné et vérifie le 201. */
    private void createCategory(Cookie token, String body) throws Exception {
        mockMvc.perform(post("/categories")
                        .with(xsrf())
                        .cookie(token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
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
}
