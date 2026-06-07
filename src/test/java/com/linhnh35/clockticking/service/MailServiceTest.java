package com.linhnh35.clockticking.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class MailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    private final MailService mailService = new MailService(null, "http://localhost:5173");

    @Test
    void sendVerificationEmail_sendsToCorrectRecipient() {
        var service = new MailService(mailSender, "http://localhost:5173");
        service.sendVerificationEmail("user@example.com", "abc123");

        var captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        assertThat(captor.getValue().getTo()).containsExactly("user@example.com");
    }

    @Test
    void sendVerificationEmail_bodyContainsVerificationUrl() {
        var service = new MailService(mailSender, "http://localhost:5173");
        service.sendVerificationEmail("user@example.com", "abc123");

        var captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        assertThat(captor.getValue().getText())
                .contains("http://localhost:5173/verify-email?token=abc123");
    }

    @Test
    void sendVerificationEmail_hasCorrectSubject() {
        var service = new MailService(mailSender, "http://localhost:5173");
        service.sendVerificationEmail("user@example.com", "abc123");

        var captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        assertThat(captor.getValue().getSubject()).isEqualTo("Verify your Clock Ticking account");
    }

    @Test
    void sendPasswordResetEmail_sendsToCorrectRecipient() {
        var service = new MailService(mailSender, "http://localhost:5173");
        service.sendPasswordResetEmail("user@example.com", "reset-token");

        var captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        assertThat(captor.getValue().getTo()).containsExactly("user@example.com");
    }

    @Test
    void sendPasswordResetEmail_bodyContainsResetUrl() {
        var service = new MailService(mailSender, "http://localhost:5173");
        service.sendPasswordResetEmail("user@example.com", "reset-token");

        var captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        assertThat(captor.getValue().getText())
                .contains("http://localhost:5173/reset-password?token=reset-token");
    }
}
