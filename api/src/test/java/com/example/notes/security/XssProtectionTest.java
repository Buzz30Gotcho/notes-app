package com.example.notes.security;

import static com.example.notes.CsrfTestUtils.xsrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
 * Protection XSS, côté API.
 *
 * <p>Rôle de l'API : ne JAMAIS renvoyer les données sous une forme que le navigateur
 * pourrait interpréter comme du HTML/JavaScript. Le texte de l'utilisateur est stocké et
 * renvoyé tel quel, dans du JSON (Content-Type application/json + nosniff + CSP stricte).
 * C'est le front (Angular) qui l'affiche ensuite comme du TEXTE (testé dans client/src/app/security).
 *
 * <p>Et même si un script réussissait à s'exécuter, il ne pourrait pas voler le JWT : cookie HttpOnly.
 */
@SpringBootTest
@AutoConfigureMockMvc
class XssProtectionTest {

    /** Charges XSS classiques. */
    private static final String SCRIPT = "<script>alert('xss')</script>";

    private static final String IMG = "<img src=x onerror=\"alert('xss')\">";

    @Autowired
    private MockMvc mockMvc;

    /** Met un texte entre guillemets JSON (échappe " et \\). */
    private static String q(String text) {
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    private Cookie register(String email, String displayName) throws Exception {
        return mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"email\": %s, \"password\": \"motdepasse123\", \"displayName\": %s }"
                                .formatted(q(email), q(displayName))))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getCookie(AuthCookieService.COOKIE_NAME);
    }

    @Test
    void note_withScript_isStoredAndReturnedAsPlainJsonText() throws Exception {
        Cookie jwt = register("xss.note@example.com", "Camille");

        String created = mockMvc.perform(post("/notes")
                        .with(xsrf())
                        .cookie(jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"title\": %s, \"content\": %s }".formatted(q(SCRIPT), q(IMG))))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String noteId = JsonPath.read(created, "$.id");

        mockMvc.perform(get("/notes/" + noteId).cookie(jwt))
                .andExpect(status().isOk())
                // Renvoyé en JSON, jamais en HTML : le navigateur ne l'interprète pas
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                // Le texte est rendu à l'identique (pas de perte de données), c'est le front qui l'échappe
                .andExpect(jsonPath("$.title").value(SCRIPT))
                .andExpect(jsonPath("$.content").value(IMG));
    }

    @Test
    void apiResponses_haveHeadersThatPreventHtmlInterpretation() throws Exception {
        Cookie jwt = register("xss.headers@example.com", "Camille");

        mockMvc.perform(get("/notes").cookie(jwt))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                // Le navigateur ne doit pas "deviner" un autre type (ex. HTML) que celui annoncé
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                // Même ouverte directement dans un onglet, une réponse de l'API ne peut exécuter aucun script
                .andExpect(header().string("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'"));
    }

    @Test
    void displayName_withScript_isReturnedAsPlainJsonText() throws Exception {
        Cookie jwt = register("xss.user@example.com", IMG);

        mockMvc.perform(get("/users/me").cookie(jwt))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.displayName").value(IMG));
    }

    @Test
    void categoryColor_withCssInjection_isRejected() throws Exception {
        // La couleur est utilisée dans un style CSS côté front : on n'accepte que la liste du contrat.
        Cookie jwt = register("xss.color@example.com", "Camille");

        mockMvc.perform(
                        post("/categories")
                                .with(xsrf())
                                .cookie(jwt)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                        { "name": "Sport", "color": "red; background:url(javascript:alert(1))" }
                        """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void jwtCookie_cannotBeReadByJavaScript() throws Exception {
        // Dernière ligne de défense : même si un script s'exécutait, il ne pourrait pas lire le JWT.
        mockMvc.perform(
                        post("/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                        { "email": "xss.cookie@example.com", "password": "motdepasse123" }
                        """))
                .andExpect(status().isCreated())
                .andExpect(cookie().httpOnly(AuthCookieService.COOKIE_NAME, true))
                .andExpect(jsonPath("$.accessToken").doesNotExist());
    }
}
