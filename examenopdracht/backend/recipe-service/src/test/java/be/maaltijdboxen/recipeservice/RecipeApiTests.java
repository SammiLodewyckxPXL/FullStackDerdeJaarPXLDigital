package be.maaltijdboxen.recipeservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RecipeApiTests {

    private static final String USER = "11111111-1111-4111-8111-111111111111";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void medewerkerMaaktReceptEnKlantZietHetWeekmenu() throws Exception {
        LocalDate monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        String body = """
                {
                  "name": "Pasta pesto",
                  "description": "Frisse pasta",
                  "image": "pasta",
                  "category": "Vegetarisch",
                  "prepTimeMinutes": 20,
                  "servings": 2,
                  "allergens": ["gluten"],
                  "tags": ["Favoriet"],
                  "weekStartDate": "%s",
                  "ingredients": [
                    {"name": "Pasta", "quantity": 200, "unit": "g"}
                  ]
                }
                """.formatted(monday);

        String created = mockMvc.perform(post("/api/recipes")
                        .header("X-USER", USER)
                        .header("X-ROLE", "MEDEWERKER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Pasta pesto"))
                .andExpect(jsonPath("$.ingredients[0].unit").value("g"))
                .andReturn().getResponse().getContentAsString();

        String id = created.replaceAll("(?s).*\"id\"\\s*:\\s*\"([^\"]+)\".*", "$1");

        mockMvc.perform(get("/api/recipes").param("weekStartDate", monday.toString())
                        .header("X-USER", "dd5729ad-46c1-4bf8-a7bd-85d3892e1b54")
                        .header("X-ROLE", "KLANT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == '" + id + "')].name").value("Pasta pesto"));

        mockMvc.perform(get("/api/recipes/" + id)
                        .header("X-USER", "dd5729ad-46c1-4bf8-a7bd-85d3892e1b54")
                        .header("X-ROLE", "KLANT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servings").value(2));
    }

    @Test
    void klantMagGeenReceptAanmaken() throws Exception {
        mockMvc.perform(post("/api/recipes")
                        .header("X-USER", "dd5729ad-46c1-4bf8-a7bd-85d3892e1b54")
                        .header("X-ROLE", "KLANT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void ontbrekendeUserContextGeeft401() throws Exception {
        mockMvc.perform(get("/api/recipes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("USER_CONTEXT_REQUIRED"));
    }
}
