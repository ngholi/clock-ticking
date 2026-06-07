package com.linhnh35.clockticking.controller;

import com.linhnh35.clockticking.dto.CountdownResponse;
import com.linhnh35.clockticking.dto.CreateCountdownRequest;
import com.linhnh35.clockticking.dto.LinkDto;
import com.linhnh35.clockticking.dto.SocialLinksDto;
import com.linhnh35.clockticking.dto.UpdateCountdownRequest;
import com.linhnh35.clockticking.service.CountdownService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class CountdownControllerTest {

    @Mock
    private CountdownService countdownService;

    @InjectMocks
    private CountdownController countdownController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        var jsonMapper = JsonMapper.builder().build();
        mockMvc = MockMvcBuilders.standaloneSetup(countdownController)
                .setMessageConverters(new JacksonJsonHttpMessageConverter(jsonMapper))
                .build();
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    // ── GET / (list mine) ────────────────────────────────────────────────────

    @Test
    void listMine_authenticated_returns200WithList() throws Exception {
        setAuthenticatedUser("owner@example.com");

        var responses = List.of(
                new CountdownResponse("slug1", null, "Event 1", Instant.parse("2027-06-01T10:00:00Z"),
                        "UTC", null, "dusk", null, null, null, null),
                new CountdownResponse("slug2", null, "Event 2", Instant.parse("2027-07-01T10:00:00Z"),
                        "UTC", null, "dusk", null, null, null, null)
        );
        when(countdownService.listByOwner("owner@example.com")).thenReturn(responses);

        mockMvc.perform(get("/api/v1/countdowns"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].publicSlug").value("slug1"))
                .andExpect(jsonPath("$[1].publicSlug").value("slug2"));
    }

    @Test
    void listMine_notAuthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/countdowns"))
                .andExpect(status().isUnauthorized());
    }

    // ── POST / (create) ──────────────────────────────────────────────────────

    @Test
    void create_validRequest_returns201WithBody() throws Exception {
        var mockResponse = new CountdownResponse(
                "abc12345", "a".repeat(64), "Test Event",
                Instant.parse("2027-06-01T10:00:00Z"),
                "UTC", null, "minimal-light", null, null, null, null
        );
        when(countdownService.create(any(CreateCountdownRequest.class), isNull())).thenReturn(mockResponse);

        mockMvc.perform(post("/api/v1/countdowns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Test Event\",\"targetDatetime\":\"2027-06-01T10:00:00\",\"timezone\":\"UTC\",\"description\":null,\"theme\":\"minimal-light\"}"))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.publicSlug").value("abc12345"))
                .andExpect(jsonPath("$.editToken").value("a".repeat(64)))
                .andExpect(jsonPath("$.title").value("Test Event"))
                .andExpect(jsonPath("$.targetDatetime").value("2027-06-01T10:00:00Z"))
                .andExpect(jsonPath("$.timezone").value("UTC"))
                .andExpect(jsonPath("$.description").isEmpty())
                .andExpect(jsonPath("$.theme").value("minimal-light"))
                .andExpect(jsonPath("$.customLinks").isEmpty())
                .andExpect(jsonPath("$.socialLinks").isEmpty())
                .andExpect(jsonPath("$.createdAt").isEmpty())
                .andExpect(jsonPath("$.updatedAt").isEmpty());
    }

    @Test
    void get_existingSlug_returns200WithBody() throws Exception {
        var mockResponse = new CountdownResponse(
                "abc12345", null, "Test Event",
                Instant.parse("2027-06-01T10:00:00Z"),
                "UTC", null, "minimal-light", null, null, null, null
        );
        when(countdownService.getBySlug("abc12345")).thenReturn(mockResponse);

        mockMvc.perform(get("/api/v1/countdowns/abc12345"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.publicSlug").value("abc12345"))
                .andExpect(jsonPath("$.title").value("Test Event"))
                .andExpect(jsonPath("$.editToken").isEmpty())
                .andExpect(jsonPath("$.targetDatetime").value("2027-06-01T10:00:00Z"))
                .andExpect(jsonPath("$.timezone").value("UTC"))
                .andExpect(jsonPath("$.description").isEmpty())
                .andExpect(jsonPath("$.theme").value("minimal-light"))
                .andExpect(jsonPath("$.customLinks").isEmpty())
                .andExpect(jsonPath("$.socialLinks").isEmpty())
                .andExpect(jsonPath("$.createdAt").isEmpty())
                .andExpect(jsonPath("$.updatedAt").isEmpty());
    }

    // ── GET /{slug}/edit ─────────────────────────────────────────────────────

    @Test
    void getForEdit_validToken_returns200WithEditToken() throws Exception {
        var mockResponse = new CountdownResponse(
                "abc12345", TOKEN, "Test Event",
                Instant.parse("2027-06-01T10:00:00Z"),
                "UTC", "A description", "minimal-light", null, null, null, null
        );
        when(countdownService.getForEdit("abc12345", TOKEN, null)).thenReturn(mockResponse);

        mockMvc.perform(get("/api/v1/countdowns/abc12345/edit").param("token", TOKEN))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.publicSlug").value("abc12345"))
                .andExpect(jsonPath("$.editToken").value(TOKEN))
                .andExpect(jsonPath("$.title").value("Test Event"))
                .andExpect(jsonPath("$.description").value("A description"));
    }

    @Test
    void getForEdit_invalidToken_returns403() throws Exception {
        when(countdownService.getForEdit("abc12345", "bad-token", null))
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN));

        mockMvc.perform(get("/api/v1/countdowns/abc12345/edit").param("token", "bad-token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void getForEdit_withJwtAuth_returns200WithoutEditToken() throws Exception {
        setAuthenticatedUser("owner@example.com");

        var mockResponse = new CountdownResponse(
                "abc12345", null, "Test Event",
                Instant.parse("2027-06-01T10:00:00Z"), "UTC", null, "dusk", null, null, null, null
        );
        when(countdownService.getForEdit("abc12345", null, "owner@example.com")).thenReturn(mockResponse);

        mockMvc.perform(get("/api/v1/countdowns/abc12345/edit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.editToken").isEmpty())
                .andExpect(jsonPath("$.title").value("Test Event"));
    }

    // ── PUT /{slug} ──────────────────────────────────────────────────────────

    @Test
    void update_validToken_returns200() throws Exception {
        var mockResponse = new CountdownResponse(
                "abc12345", TOKEN, "Updated Title",
                Instant.parse("2027-12-31T16:59:00Z"),
                "Asia/Ho_Chi_Minh", "New description", "gradient-ocean", null, null, null, null
        );
        when(countdownService.update(eq("abc12345"), any(UpdateCountdownRequest.class), isNull()))
                .thenReturn(mockResponse);

        mockMvc.perform(put("/api/v1/countdowns/abc12345")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Updated Title\",\"targetDatetime\":\"2027-12-31T23:59:00\"," +
                                 "\"timezone\":\"Asia/Ho_Chi_Minh\",\"description\":\"New description\"," +
                                 "\"theme\":\"gradient-ocean\",\"editToken\":\"" + TOKEN + "\"}"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.publicSlug").value("abc12345"))
                .andExpect(jsonPath("$.editToken").value(TOKEN))
                .andExpect(jsonPath("$.title").value("Updated Title"))
                .andExpect(jsonPath("$.timezone").value("Asia/Ho_Chi_Minh"))
                .andExpect(jsonPath("$.theme").value("gradient-ocean"));
    }

    @Test
    void update_invalidToken_returns403() throws Exception {
        when(countdownService.update(eq("abc12345"), any(UpdateCountdownRequest.class), isNull()))
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN));

        mockMvc.perform(put("/api/v1/countdowns/abc12345")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Title\",\"targetDatetime\":\"2027-01-01T00:00:00\"," +
                                 "\"timezone\":\"UTC\",\"editToken\":\"wrong-token\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void update_withJwtAuth_returns200() throws Exception {
        setAuthenticatedUser("owner@example.com");

        var mockResponse = new CountdownResponse(
                "abc12345", null, "Updated Title",
                Instant.parse("2027-12-31T16:59:00Z"),
                "UTC", null, "dusk", null, null, null, null
        );
        when(countdownService.update(eq("abc12345"), any(UpdateCountdownRequest.class), eq("owner@example.com")))
                .thenReturn(mockResponse);

        mockMvc.perform(put("/api/v1/countdowns/abc12345")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Updated Title\",\"targetDatetime\":\"2027-12-31T23:59:00\",\"timezone\":\"UTC\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated Title"))
                .andExpect(jsonPath("$.editToken").isEmpty());
    }

    // ── DELETE /{slug} ───────────────────────────────────────────────────────

    @Test
    void delete_validToken_returns204() throws Exception {
        mockMvc.perform(delete("/api/v1/countdowns/abc12345").param("editToken", TOKEN))
                .andExpect(status().isNoContent());

        verify(countdownService).delete("abc12345", TOKEN, null);
    }

    @Test
    void delete_invalidToken_returns403() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN))
                .when(countdownService).delete("abc12345", "bad-token", null);

        mockMvc.perform(delete("/api/v1/countdowns/abc12345").param("editToken", "bad-token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void delete_withJwtAuth_returns204() throws Exception {
        setAuthenticatedUser("owner@example.com");

        mockMvc.perform(delete("/api/v1/countdowns/abc12345"))
                .andExpect(status().isNoContent());

        verify(countdownService).delete("abc12345", null, "owner@example.com");
    }

    // ── customLinks / socialLinks ────────────────────────────────────────────

    @Test
    void create_withCustomLinksAndSocialLinks_returns201WithNestedObjects() throws Exception {
        var mockResponse = new CountdownResponse(
                "abc12345", "a".repeat(64), "Concert",
                Instant.parse("2027-06-01T20:00:00Z"), "UTC", null, "dusk",
                List.of(new LinkDto("Buy tickets", "https://example.com/tickets")),
                new SocialLinksDto("https://x.com/user", null, null, null, null),
                null, null
        );
        when(countdownService.create(any(CreateCountdownRequest.class), isNull())).thenReturn(mockResponse);

        mockMvc.perform(post("/api/v1/countdowns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Concert\",\"targetDatetime\":\"2027-06-01T20:00:00\",\"timezone\":\"UTC\"," +
                                 "\"customLinks\":[{\"label\":\"Buy tickets\",\"url\":\"https://example.com/tickets\"}]," +
                                 "\"socialLinks\":{\"twitter\":\"https://x.com/user\"}}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customLinks").isArray())
                .andExpect(jsonPath("$.customLinks[0].label").value("Buy tickets"))
                .andExpect(jsonPath("$.customLinks[0].url").value("https://example.com/tickets"))
                .andExpect(jsonPath("$.socialLinks.twitter").value("https://x.com/user"))
                .andExpect(jsonPath("$.socialLinks.instagram").isEmpty());
    }

    @Test
    void get_withCustomLinksAndSocialLinks_returnsNestedObjects() throws Exception {
        var mockResponse = new CountdownResponse(
                "abc12345", null, "Concert",
                Instant.parse("2027-06-01T20:00:00Z"), "UTC", null, "dusk",
                List.of(
                        new LinkDto("Buy tickets", "https://example.com/tickets"),
                        new LinkDto("RSVP", "https://example.com/rsvp")
                ),
                new SocialLinksDto(null, "https://instagram.com/event", null, "https://youtube.com/@event", null),
                null, null
        );
        when(countdownService.getBySlug("abc12345")).thenReturn(mockResponse);

        mockMvc.perform(get("/api/v1/countdowns/abc12345"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customLinks").isArray())
                .andExpect(jsonPath("$.customLinks.length()").value(2))
                .andExpect(jsonPath("$.customLinks[0].label").value("Buy tickets"))
                .andExpect(jsonPath("$.customLinks[1].label").value("RSVP"))
                .andExpect(jsonPath("$.socialLinks.instagram").value("https://instagram.com/event"))
                .andExpect(jsonPath("$.socialLinks.youtube").value("https://youtube.com/@event"))
                .andExpect(jsonPath("$.socialLinks.twitter").isEmpty());
    }

    @Test
    void update_withCustomLinksAndSocialLinks_returns200WithNestedObjects() throws Exception {
        var mockResponse = new CountdownResponse(
                "abc12345", TOKEN, "Updated",
                Instant.parse("2027-12-31T16:59:00Z"), "UTC", null, "dusk",
                List.of(new LinkDto("Venue", "https://venue.example.com")),
                new SocialLinksDto(null, null, null, null, "https://tiktok.com/@event"),
                null, null
        );
        when(countdownService.update(eq("abc12345"), any(UpdateCountdownRequest.class), isNull()))
                .thenReturn(mockResponse);

        mockMvc.perform(put("/api/v1/countdowns/abc12345")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Updated\",\"targetDatetime\":\"2027-12-31T23:59:00\"," +
                                 "\"timezone\":\"UTC\",\"editToken\":\"" + TOKEN + "\"," +
                                 "\"customLinks\":[{\"label\":\"Venue\",\"url\":\"https://venue.example.com\"}]," +
                                 "\"socialLinks\":{\"tiktok\":\"https://tiktok.com/@event\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customLinks[0].label").value("Venue"))
                .andExpect(jsonPath("$.socialLinks.tiktok").value("https://tiktok.com/@event"))
                .andExpect(jsonPath("$.socialLinks.twitter").isEmpty());
    }

    @Test
    void create_withNullCustomLinksAndSocialLinks_returns201WithNullFields() throws Exception {
        var mockResponse = new CountdownResponse(
                "abc12345", "a".repeat(64), "Simple Event",
                Instant.parse("2027-06-01T10:00:00Z"), "UTC", null, "dusk",
                null, null, null, null
        );
        when(countdownService.create(any(CreateCountdownRequest.class), isNull())).thenReturn(mockResponse);

        mockMvc.perform(post("/api/v1/countdowns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Simple Event\",\"targetDatetime\":\"2027-06-01T10:00:00\",\"timezone\":\"UTC\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customLinks").isEmpty())
                .andExpect(jsonPath("$.socialLinks").isEmpty());
    }

    // ── helpers ─────────────────────────────────────────────────────────────

    static final String TOKEN = "a".repeat(64);

    private void setAuthenticatedUser(String email) {
        var auth = new UsernamePasswordAuthenticationToken(email, null, Collections.emptyList());
        SecurityContextHolder.setContext(new SecurityContextImpl(auth));
    }
}
