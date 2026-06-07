package com.linhnh35.clockticking.controller;

import com.linhnh35.clockticking.EnabledIfDockerAvailable;
import com.linhnh35.clockticking.TestcontainersConfiguration;
import com.linhnh35.clockticking.repository.CountdownRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@EnabledIfDockerAvailable
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class CountdownControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CountdownRepository countdownRepository;

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @BeforeEach
    void clean() {
        countdownRepository.deleteAll();
    }

    // ── POST /api/v1/countdowns ──────────────────────────────────────────────

    @Test
    void create_minimalRequest_returns201WithAllFields() throws Exception {
        mockMvc.perform(post("/api/v1/countdowns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Launch Day","targetDatetime":"2027-01-01T12:00:00","timezone":"UTC"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.publicSlug").isNotEmpty())
                .andExpect(jsonPath("$.editToken").isNotEmpty())
                .andExpect(jsonPath("$.title").value("Launch Day"))
                .andExpect(jsonPath("$.timezone").value("UTC"))
                .andExpect(jsonPath("$.theme").value("dusk"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());
    }

    @Test
    void create_defaultsThemeToDusk_whenThemeOmitted() throws Exception {
        mockMvc.perform(post("/api/v1/countdowns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Event","targetDatetime":"2027-06-01T00:00:00","timezone":"UTC"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.theme").value("dusk"));
    }

    @Test
    void create_withExplicitTheme_persistsTheme() throws Exception {
        mockMvc.perform(post("/api/v1/countdowns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Event","targetDatetime":"2027-06-01T00:00:00","timezone":"UTC","theme":"gradient-ocean"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.theme").value("gradient-ocean"));
    }

    @Test
    void create_withCustomLinksAndSocialLinks_returns201WithNestedObjects() throws Exception {
        mockMvc.perform(post("/api/v1/countdowns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Concert",
                                  "targetDatetime": "2027-06-01T20:00:00",
                                  "timezone": "UTC",
                                  "customLinks": [
                                    {"label": "Buy tickets", "url": "https://example.com/tickets"},
                                    {"label": "RSVP", "url": "https://example.com/rsvp"}
                                  ],
                                  "socialLinks": {"twitter": "https://x.com/event", "instagram": "https://instagram.com/event"}
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customLinks", hasSize(2)))
                .andExpect(jsonPath("$.customLinks[0].label").value("Buy tickets"))
                .andExpect(jsonPath("$.customLinks[0].url").value("https://example.com/tickets"))
                .andExpect(jsonPath("$.customLinks[1].label").value("RSVP"))
                .andExpect(jsonPath("$.socialLinks.twitter").value("https://x.com/event"))
                .andExpect(jsonPath("$.socialLinks.instagram").value("https://instagram.com/event"))
                .andExpect(jsonPath("$.socialLinks.youtube").isEmpty());
    }

    @Test
    void create_twoCountdowns_eachGetUniqueSlug() throws Exception {
        var slug1 = extractSlug(createAndReturn("Event A", "2027-01-01T00:00:00", "UTC"));
        var slug2 = extractSlug(createAndReturn("Event B", "2027-01-01T00:00:00", "UTC"));

        assert !slug1.equals(slug2) : "Slugs should be unique";
    }

    // ── GET /api/v1/countdowns/{slug} ────────────────────────────────────────

    @Test
    void get_existingSlug_returns200WithoutEditToken() throws Exception {
        var created = parseCreated(createAndReturn("Public Event", "2027-03-01T09:00:00", "UTC"));

        mockMvc.perform(get("/api/v1/countdowns/{slug}", created.slug()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.publicSlug").value(created.slug()))
                .andExpect(jsonPath("$.editToken").isEmpty())
                .andExpect(jsonPath("$.title").value("Public Event"))
                .andExpect(jsonPath("$.timezone").value("UTC"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());
    }

    @Test
    void get_nonExistingSlug_returns404() throws Exception {
        mockMvc.perform(get("/api/v1/countdowns/doesnotexist"))
                .andExpect(status().isNotFound());
    }

    @Test
    void get_preservesCustomLinksAndSocialLinks() throws Exception {
        var body = """
                {
                  "title": "Linked Event",
                  "targetDatetime": "2027-05-01T18:00:00",
                  "timezone": "UTC",
                  "customLinks": [{"label": "Venue", "url": "https://venue.example.com"}],
                  "socialLinks": {"youtube": "https://youtube.com/@event"}
                }
                """;
        var json = mockMvc.perform(post("/api/v1/countdowns")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        var slug = extractSlug(json);

        mockMvc.perform(get("/api/v1/countdowns/{slug}", slug))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customLinks", hasSize(1)))
                .andExpect(jsonPath("$.customLinks[0].label").value("Venue"))
                .andExpect(jsonPath("$.customLinks[0].url").value("https://venue.example.com"))
                .andExpect(jsonPath("$.socialLinks.youtube").value("https://youtube.com/@event"))
                .andExpect(jsonPath("$.socialLinks.twitter").isEmpty());
    }

    // ── GET /api/v1/countdowns/{slug}/edit ───────────────────────────────────

    @Test
    void getForEdit_validToken_returns200WithEditToken() throws Exception {
        var created = parseCreated(createAndReturn("Edit Me", "2027-04-01T10:00:00", "UTC"));

        mockMvc.perform(get("/api/v1/countdowns/{slug}/edit", created.slug())
                        .param("token", created.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicSlug").value(created.slug()))
                .andExpect(jsonPath("$.editToken").value(created.token()))
                .andExpect(jsonPath("$.title").value("Edit Me"));
    }

    @Test
    void getForEdit_invalidToken_returns403() throws Exception {
        var created = parseCreated(createAndReturn("Private Event", "2027-04-01T10:00:00", "UTC"));

        mockMvc.perform(get("/api/v1/countdowns/{slug}/edit", created.slug())
                        .param("token", "bad-token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void getForEdit_nonExistingSlug_returns404() throws Exception {
        mockMvc.perform(get("/api/v1/countdowns/doesnotexist/edit")
                        .param("token", "any-token"))
                .andExpect(status().isNotFound());
    }

    // ── PUT /api/v1/countdowns/{slug} ────────────────────────────────────────

    @Test
    void update_validRequest_returns200WithUpdatedFields() throws Exception {
        var created = parseCreated(createAndReturn("Original Title", "2027-01-01T12:00:00", "UTC"));

        mockMvc.perform(put("/api/v1/countdowns/{slug}", created.slug())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Updated Title",
                                  "targetDatetime": "2027-12-31T23:59:00",
                                  "timezone": "Asia/Ho_Chi_Minh",
                                  "description": "A new description",
                                  "theme": "gradient-ocean",
                                  "editToken": "%s"
                                }
                                """.formatted(created.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicSlug").value(created.slug()))
                .andExpect(jsonPath("$.editToken").value(created.token()))
                .andExpect(jsonPath("$.title").value("Updated Title"))
                .andExpect(jsonPath("$.timezone").value("Asia/Ho_Chi_Minh"))
                .andExpect(jsonPath("$.description").value("A new description"))
                .andExpect(jsonPath("$.theme").value("gradient-ocean"));
    }

    @Test
    void update_invalidToken_returns403() throws Exception {
        var created = parseCreated(createAndReturn("Event", "2027-01-01T12:00:00", "UTC"));

        mockMvc.perform(put("/api/v1/countdowns/{slug}", created.slug())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Hack","targetDatetime":"2027-01-01T00:00:00","timezone":"UTC","editToken":"wrong-token"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void update_nonExistingSlug_returns404() throws Exception {
        mockMvc.perform(put("/api/v1/countdowns/doesnotexist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"X","targetDatetime":"2027-01-01T00:00:00","timezone":"UTC","editToken":"any"}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void update_withCustomLinksAndSocialLinks_returns200WithUpdatedLinks() throws Exception {
        var created = parseCreated(createAndReturn("Linked Event", "2027-07-04T18:00:00", "UTC"));

        mockMvc.perform(put("/api/v1/countdowns/{slug}", created.slug())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Linked Event",
                                  "targetDatetime": "2027-07-04T18:00:00",
                                  "timezone": "UTC",
                                  "editToken": "%s",
                                  "customLinks": [{"label": "Venue", "url": "https://venue.example.com"}],
                                  "socialLinks": {"tiktok": "https://tiktok.com/@event"}
                                }
                                """.formatted(created.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customLinks", hasSize(1)))
                .andExpect(jsonPath("$.customLinks[0].label").value("Venue"))
                .andExpect(jsonPath("$.customLinks[0].url").value("https://venue.example.com"))
                .andExpect(jsonPath("$.socialLinks.tiktok").value("https://tiktok.com/@event"))
                .andExpect(jsonPath("$.socialLinks.twitter").isEmpty());
    }

    @Test
    void update_clearingCustomLinksAndSocialLinks_returns200WithNullLinks() throws Exception {
        var body = """
                {
                  "title": "Event",
                  "targetDatetime": "2027-07-04T18:00:00",
                  "timezone": "UTC",
                  "customLinks": [{"label": "Old", "url": "https://old.example.com"}],
                  "socialLinks": {"twitter": "https://x.com/old"}
                }
                """;
        var created = parseCreated(mockMvc.perform(post("/api/v1/countdowns")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());

        mockMvc.perform(put("/api/v1/countdowns/{slug}", created.slug())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Event","targetDatetime":"2027-07-04T18:00:00","timezone":"UTC","editToken":"%s"}
                                """.formatted(created.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customLinks").isEmpty())
                .andExpect(jsonPath("$.socialLinks").isEmpty());
    }

    // ── DELETE /api/v1/countdowns/{slug} ─────────────────────────────────────

    @Test
    void delete_validToken_returns204AndCountdownIsGone() throws Exception {
        var created = parseCreated(createAndReturn("Delete Me", "2027-01-01T12:00:00", "UTC"));

        mockMvc.perform(delete("/api/v1/countdowns/{slug}", created.slug())
                        .param("editToken", created.token()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/countdowns/{slug}", created.slug()))
                .andExpect(status().isNotFound());
    }

    @Test
    void delete_invalidToken_returns403AndCountdownStillExists() throws Exception {
        var created = parseCreated(createAndReturn("Keep Me", "2027-01-01T12:00:00", "UTC"));

        mockMvc.perform(delete("/api/v1/countdowns/{slug}", created.slug())
                        .param("editToken", "wrong-token"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/countdowns/{slug}", created.slug()))
                .andExpect(status().isOk());
    }

    @Test
    void delete_nonExistingSlug_returns404() throws Exception {
        mockMvc.perform(delete("/api/v1/countdowns/doesnotexist")
                        .param("editToken", "any-token"))
                .andExpect(status().isNotFound());
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private record CreatedCountdown(String slug, String token) {}

    private String createAndReturn(String title, String targetDatetime, String timezone) throws Exception {
        return mockMvc.perform(post("/api/v1/countdowns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"%s","targetDatetime":"%s","timezone":"%s"}
                                """.formatted(title, targetDatetime, timezone)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
    }

    private String extractSlug(String json) throws Exception {
        return JSON.readTree(json).get("publicSlug").asString();
    }

    private CreatedCountdown parseCreated(String json) throws Exception {
        JsonNode node = JSON.readTree(json);
        return new CreatedCountdown(node.get("publicSlug").asString(), node.get("editToken").asString());
    }
}
