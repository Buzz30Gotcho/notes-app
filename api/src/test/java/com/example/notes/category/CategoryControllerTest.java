package com.example.notes.category;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

/**
 * Tests des endpoints GET et POST /categories (routes protégées par JWT).
 * Chaque test inscrit son propre utilisateur (e-mail unique) pour ne pas dépendre des autres.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    /** Inscrit un utilisateur et renvoie son token. */
    private String registerAndGetToken(String email) throws Exception {
        String body = """
                {
                  "email": "%s",
                  "password": "motdepasse123"
                }
                """.formatted(email);

        String response = mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        return JsonPath.read(response, "$.accessToken");
    }

    /** Crée une catégorie avec le token donné et vérifie le 201. */
    private void createCategory(String token, String body) throws Exception {
        mockMvc.perform(post("/categories")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void create_returns201_withColor() throws Exception {
        String token = registerAndGetToken("cat.create@example.com");

        mockMvc.perform(post("/categories")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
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
        String token = registerAndGetToken("cat.nocolor@example.com");

        mockMvc.perform(post("/categories")
                .header("Authorization", "Bearer " + token)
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
        String token = registerAndGetToken("cat.blank@example.com");

        mockMvc.perform(post("/categories")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "name": "   " }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void create_returns400_whenColorNotInPalette() throws Exception {
        String token = registerAndGetToken("cat.badcolor@example.com");

        mockMvc.perform(post("/categories")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "name": "Travail", "color": "#123456" }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void create_returns401_withoutToken() throws Exception {
        mockMvc.perform(post("/categories")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "name": "Sport" }
                        """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void list_returns200_withOnlyTheUsersCategories() throws Exception {
        String camille = registerAndGetToken("cat.camille@example.com");
        String sam = registerAndGetToken("cat.sam@example.com");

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
        mockMvc.perform(get("/categories")
                .header("Authorization", "Bearer " + camille))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[?(@.name == 'Travail')]").isEmpty());

        // Et Sam ne voit que la sienne.
        mockMvc.perform(get("/categories")
                .header("Authorization", "Bearer " + sam))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Travail"));
    }

    @Test
    void list_returns200_withEmptyList_forNewUser() throws Exception {
        String token = registerAndGetToken("cat.empty@example.com");

        mockMvc.perform(get("/categories")
                .header("Authorization", "Bearer " + token))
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
