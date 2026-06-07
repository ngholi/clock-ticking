package com.linhnh35.clockticking.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class MailService {

    private final JavaMailSender mailSender;
    private final String frontendUrl;

    public MailService(JavaMailSender mailSender, @Value("${app.frontend-url}") String frontendUrl) {
        this.mailSender = mailSender;
        this.frontendUrl = frontendUrl;
    }

    public void sendVerificationEmail(String to, String token) {
        var verificationUrl = frontendUrl + "/verify-email?token=" + token;
        var message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject("Verify your Clock Ticking account");
        message.setText("Click the link below to verify your email address:\n\n" + verificationUrl);
        mailSender.send(message);
    }

    public void sendPasswordResetEmail(String to, String token) {
        var resetUrl = frontendUrl + "/reset-password?token=" + token;
        var message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject("Reset your Clock Ticking password");
        message.setText("Click the link below to reset your password (expires in 1 hour):\n\n" + resetUrl);
        mailSender.send(message);
    }
}
