package com.linhnh35.clockticking.controller;

import com.linhnh35.clockticking.dto.CountdownResponse;
import com.linhnh35.clockticking.dto.CreateCountdownRequest;
import com.linhnh35.clockticking.service.CountdownService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

    @Test
    void create_validRequest_returns201WithBody() throws Exception {
        var mockResponse = new CountdownResponse(
                "abc12345", "a".repeat(64), "Test Event",
                Instant.parse("2027-06-01T10:00:00Z"),
                "UTC", null, "minimal-light", null, null, null, null
        );
        when(countdownService.create(any(CreateCountdownRequest.class))).thenReturn(mockResponse);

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
}
