package com.example.notes.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Tests de l'endpoint POST /auth/register, un cas par code de réponse du
 * contrat.
 * NB : MockMvc ne tient pas compte du context-path /api, le chemin testé est
 * donc /auth/register.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @Test
        void register_returns201_withTokenAndUser() throws Exception {
                String body = """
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
                                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                                .andExpect(jsonPath("$.user.id").isNotEmpty())
                                .andExpect(jsonPath("$.user.displayName").value("Camille"))
                                .andExpect(jsonPath("$.user.email").value("camille.ok@example.com"));
        }

        @Test
        void register_returns201_withoutDisplayName() throws Exception {
                // displayName est facultatif : on peut s'inscrire sans donner de nom.
                String body = """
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
                String body = """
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
                String body = """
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
                String body = """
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
        void login_returns200_withTokenAndUser() throws Exception {
                String body = """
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
                                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                                .andExpect(jsonPath("$.user.email").value("login.ok@example.com"));

        }

        @Test
        void login_returns401_whenPasswordWrong() throws Exception {
                String registerBody = """
                                {
                                  "email": "wrong.pwd@example.com",
                                  "password": "motdepasse123"
                                }
                                """;
                String loginBody = """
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
                String body = """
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
                String body = """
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

}
