package com.linhnh35.clockticking.service;

import com.resend.Resend;
import com.resend.core.exception.ResendException;
import com.resend.services.emails.model.CreateEmailOptions;
import com.linhnh35.clockticking.model.OutboxEmail;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MailService {

    private final Resend resend;
    private final String from;

    public MailService(Resend resend, @Value("${resend.from}") String from) {
        this.resend = resend;
        this.from = from;
    }

    public void send(String to, String subject, String body) {
        var request = CreateEmailOptions.builder()
                .from(from)
                .to(to)
                .subject(subject)
                .text(body)
                .build();
        try {
            resend.emails().send(request);
        } catch (ResendException e) {
            throw new RuntimeException("Failed to send email to " + to, e);
        }
    }

    public void sendBatch(List<OutboxEmail> emails) {
        var options = emails.stream()
                .map(e -> CreateEmailOptions.builder()
                        .from(from)
                        .to(e.getRecipient())
                        .subject(e.getSubject())
                        .text(e.getBody())
                        .build())
                .toList();
        try {
            resend.batch().send(options);
        } catch (ResendException e) {
            throw new RuntimeException("Batch send failed", e);
        }
    }
}
