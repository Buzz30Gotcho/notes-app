package com.example.notes.auth;

import static com.example.notes.CsrfTestUtils.xsrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Tests des endpoints GET et PATCH /users/me (routes protégées par JWT).
 */
@SpringBootTest
@AutoConfigureMockMvc
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    /** Inscrit un utilisateur et renvoie son cookie JWT (access_token). */
    private Cookie registerAndGetToken(String email) throws Exception {
        String body =
                """
                {
                  "displayName": "Camille",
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

    @Test
    void me_returns200_withValidToken() throws Exception {
        Cookie token = registerAndGetToken("me.ok@example.com");

        mockMvc.perform(get("/users/me").cookie(token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.displayName").value("Camille"))
                .andExpect(jsonPath("$.email").value("me.ok@example.com"));
    }

    @Test
    void me_returns401_withoutToken() throws Exception {
        mockMvc.perform(get("/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void me_returns401_withInvalidToken() throws Exception {
        mockMvc.perform(get("/users/me").cookie(new Cookie(AuthCookieService.COOKIE_NAME, "pas-un-vrai-token")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void me_returns401_withTamperedToken() throws Exception {
        // Un vrai token modifié à la fin : la signature ne correspond plus.
        Cookie token = registerAndGetToken("me.tampered@example.com");

        mockMvc.perform(get("/users/me").cookie(new Cookie(AuthCookieService.COOKIE_NAME, token.getValue() + "abc")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void updateMe_returns200_andChangesDisplayName() throws Exception {
        Cookie token = registerAndGetToken("profile.update@example.com");
        mockMvc.perform(patch("/users/me")
                        .with(xsrf())
                        .cookie(token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        { "displayName": "Alex" }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Alex"));
    }

    @Test
    void updateMe_removesDisplayName_whenNull() throws Exception {
        // L'utilisateur s'appelle "Camille" à l'inscription : null retire ce nom.
        Cookie token = registerAndGetToken("profile.null@example.com");
        mockMvc.perform(patch("/users/me")
                        .with(xsrf())
                        .cookie(token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        { "displayName": null }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").doesNotExist());

        // Le changement est bien enregistré en base.
        mockMvc.perform(get("/users/me").cookie(token))
                .andExpect(jsonPath("$.displayName").doesNotExist());
    }

    @Test
    void updateMe_returns400_whenTooLong() throws Exception {
        Cookie token = registerAndGetToken("profile.long@example.com");
        mockMvc.perform(patch("/users/me")
                        .with(xsrf())
                        .cookie(token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        { "displayName": "%s" }
                        """
                                .formatted("a".repeat(51))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());

        // Le nom n'a pas changé.
        mockMvc.perform(get("/users/me").cookie(token))
                .andExpect(jsonPath("$.displayName").value("Camille"));
    }

    @Test
    void updateMe_returns403_withoutCsrf() throws Exception {
        // Sans le jeton CSRF, la modification est refusée (protection contre les requêtes forgées).
        Cookie token = registerAndGetToken("profile.csrf@example.com");
        mockMvc.perform(patch("/users/me")
                        .cookie(token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        { "displayName": "Pirate" }
                        """))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/users/me").cookie(token))
                .andExpect(jsonPath("$.displayName").value("Camille"));
    }
}
