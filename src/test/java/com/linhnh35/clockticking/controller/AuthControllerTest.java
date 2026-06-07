package com.linhnh35.clockticking.controller;

import com.linhnh35.clockticking.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(authController)
                .setMessageConverters(new JacksonJsonHttpMessageConverter(JsonMapper.builder().build()))
                .build();
    }

    // ── POST /register ────────────────────────────────────────────────────────

    @Test
    void register_validRequest_returns201() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"user@example.com","password":"secret123"}
                                """))
                .andExpect(status().isCreated());
    }

    @Test
    void register_duplicateEmail_returns409() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.CONFLICT))
                .when(authService).register(any());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"taken@example.com","password":"secret123"}
                                """))
                .andExpect(status().isConflict());
    }

    // ── POST /verify-email ────────────────────────────────────────────────────

    @Test
    void verifyEmail_validToken_returns200() throws Exception {
        mockMvc.perform(post("/api/v1/auth/verify-email").param("token", "valid-token"))
                .andExpect(status().isOk());
    }

    @Test
    void verifyEmail_invalidToken_returns404() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
                .when(authService).verifyEmail("bad-token");

        mockMvc.perform(post("/api/v1/auth/verify-email").param("token", "bad-token"))
                .andExpect(status().isNotFound());
    }

    @Test
    void verifyEmail_expiredToken_returns400() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST))
                .when(authService).verifyEmail("expired-token");

        mockMvc.perform(post("/api/v1/auth/verify-email").param("token", "expired-token"))
                .andExpect(status().isBadRequest());
    }
}
