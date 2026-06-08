package com.linhnh35.clockticking.service;

import com.linhnh35.clockticking.model.OutboxEmail;
import com.linhnh35.clockticking.repository.OutboxEmailRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OutboxEmailServiceTest {

    @Mock private OutboxEmailRepository outboxEmailRepository;

    private OutboxEmailService outboxEmailService;

    @BeforeEach
    void setup() {
        outboxEmailService = new OutboxEmailService(outboxEmailRepository, "http://localhost:5173");
    }

    @Test
    void enqueueVerificationEmail_savesRowWithCorrectFields() {
        outboxEmailService.enqueueVerificationEmail("user@example.com", "abc123");

        var captor = ArgumentCaptor.forClass(OutboxEmail.class);
        verify(outboxEmailRepository).save(captor.capture());
        var saved = captor.getValue();
        assertThat(saved.getRecipient()).isEqualTo("user@example.com");
        assertThat(saved.getSubject()).isEqualTo("Verify your Clock Ticking account");
        assertThat(saved.getBody()).contains("http://localhost:5173/verify-email?token=abc123");
        assertThat(saved.getStatus()).isEqualTo(OutboxEmail.Status.PENDING);
    }

    @Test
    void enqueuePasswordResetEmail_savesRowWithCorrectFields() {
        outboxEmailService.enqueuePasswordResetEmail("user@example.com", "reset-token");

        var captor = ArgumentCaptor.forClass(OutboxEmail.class);
        verify(outboxEmailRepository).save(captor.capture());
        var saved = captor.getValue();
        assertThat(saved.getRecipient()).isEqualTo("user@example.com");
        assertThat(saved.getSubject()).isEqualTo("Reset your Clock Ticking password");
        assertThat(saved.getBody()).contains("http://localhost:5173/reset-password?token=reset-token");
        assertThat(saved.getStatus()).isEqualTo(OutboxEmail.Status.PENDING);
    }
}
