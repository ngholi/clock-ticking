package com.linhnh35.clockticking.service;

import com.linhnh35.clockticking.model.OutboxEmail;
import com.linhnh35.clockticking.repository.OutboxEmailRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OutboxEmailService {

    // NOTE: designed to be called from within an active @Transactional context (AuthService)
    private final OutboxEmailRepository outboxEmailRepository;
    private final String frontendUrl;

    public OutboxEmailService(OutboxEmailRepository outboxEmailRepository,
                              @Value("${app.frontend-url}") String frontendUrl) {
        this.outboxEmailRepository = outboxEmailRepository;
        this.frontendUrl = frontendUrl;
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void enqueueVerificationEmail(String to, String token) {
        var email = new OutboxEmail();
        email.setRecipient(to);
        email.setSubject("Verify your Clock Ticking account");
        email.setBody("Click the link below to verify your email address:\n\n"
                + frontendUrl + "/verify-email?token=" + token);
        outboxEmailRepository.save(email);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void enqueuePasswordResetEmail(String to, String token) {
        var email = new OutboxEmail();
        email.setRecipient(to);
        email.setSubject("Reset your Clock Ticking password");
        email.setBody("Click the link below to reset your password (expires in 1 hour):\n\n"
                + frontendUrl + "/reset-password?token=" + token);
        outboxEmailRepository.save(email);
    }
}
