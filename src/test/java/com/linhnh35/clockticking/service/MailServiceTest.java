package com.linhnh35.clockticking.service;

import com.resend.Resend;
import com.resend.core.exception.ResendException;
import com.resend.services.emails.Emails;
import com.resend.services.emails.model.CreateEmailOptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MailServiceTest {

    @Mock private Resend resend;
    @Mock private Emails emails;

    private MailService mailService;

    @BeforeEach
    void setup() {
        when(resend.emails()).thenReturn(emails);
        mailService = new MailService(resend, "noreply@clockticking.com");
    }

    @Test
    void send_passesCorrectFieldsToResend() throws ResendException {
        mailService.send("user@example.com", "Test Subject", "Test body");

        var captor = ArgumentCaptor.forClass(CreateEmailOptions.class);
        verify(emails).send(captor.capture());
        assertThat(captor.getValue().getTo()).containsExactly("user@example.com");
        assertThat(captor.getValue().getSubject()).isEqualTo("Test Subject");
        assertThat(captor.getValue().getText()).isEqualTo("Test body");
        assertThat(captor.getValue().getFrom()).isEqualTo("noreply@clockticking.com");
    }

    @Test
    void send_resendThrows_wrapsInRuntimeException() throws ResendException {
        doThrow(new ResendException("API error")).when(emails).send(any());

        assertThatThrownBy(() -> mailService.send("user@example.com", "subj", "body"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to send email");
    }
}
