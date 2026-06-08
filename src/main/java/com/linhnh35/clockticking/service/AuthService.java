package com.linhnh35.clockticking.service;

import com.linhnh35.clockticking.dto.ForgotPasswordRequest;
import com.linhnh35.clockticking.dto.LoginRequest;
import com.linhnh35.clockticking.dto.RegisterRequest;
import com.linhnh35.clockticking.dto.ResetPasswordRequest;
import com.linhnh35.clockticking.model.EmailVerificationToken;
import com.linhnh35.clockticking.model.PasswordResetToken;
import com.linhnh35.clockticking.model.RefreshToken;
import com.linhnh35.clockticking.model.User;
import com.linhnh35.clockticking.repository.EmailVerificationTokenRepository;
import com.linhnh35.clockticking.repository.PasswordResetTokenRepository;
import com.linhnh35.clockticking.repository.RefreshTokenRepository;
import com.linhnh35.clockticking.repository.UserRepository;
import com.linhnh35.clockticking.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;

@Service
public class AuthService {

    public record LoginResult(String accessToken, String refreshToken) {}

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailVerificationTokenRepository tokenRepository;
    private final OutboxEmailService outboxEmailService;
    private final JwtService jwtService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       EmailVerificationTokenRepository tokenRepository, OutboxEmailService outboxEmailService,
                       JwtService jwtService, RefreshTokenRepository refreshTokenRepository,
                       PasswordResetTokenRepository passwordResetTokenRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenRepository = tokenRepository;
        this.outboxEmailService = outboxEmailService;
        this.jwtService = jwtService;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
    }

    @Transactional
    public void register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        var user = new User();
        user.setEmail(request.email());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        userRepository.save(user);

        var verificationToken = new EmailVerificationToken();
        verificationToken.setUser(user);
        verificationToken.setToken(generateSecureToken());
        verificationToken.setExpiresAt(Instant.now().plus(Duration.ofHours(24)));
        tokenRepository.save(verificationToken);

        outboxEmailService.enqueueVerificationEmail(user.getEmail(), verificationToken.getToken());
    }

    @Transactional
    public void verifyEmail(String tokenValue) {
        var verificationToken = tokenRepository.findByToken(tokenValue)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invalid verification token"));

        if (verificationToken.getExpiresAt().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Verification token has expired");
        }

        var user = verificationToken.getUser();
        user.setEmailVerified(true);
        userRepository.save(user);
        tokenRepository.delete(verificationToken);
    }

    @Transactional
    public LoginResult login(LoginRequest request) {
        var user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }

        if (!user.isEmailVerified()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Email address not verified");
        }

        return buildLoginResult(user);
    }

    @Transactional
    public LoginResult refresh(String opaqueToken) {
        var stored = refreshTokenRepository.findByToken(opaqueToken)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));

        if (stored.getExpiresAt().isBefore(Instant.now())) {
            refreshTokenRepository.delete(stored);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token expired");
        }

        var user = stored.getUser();
        refreshTokenRepository.delete(stored);
        return buildLoginResult(user);
    }

    @Transactional
    public void logout(String opaqueToken) {
        refreshTokenRepository.findByToken(opaqueToken)
                .ifPresent(refreshTokenRepository::delete);
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        userRepository.findByEmail(request.email()).ifPresent(user -> {
            passwordResetTokenRepository.deleteByUser(user);

            var resetToken = new PasswordResetToken();
            resetToken.setUser(user);
            resetToken.setToken(generateSecureToken());
            resetToken.setExpiresAt(Instant.now().plus(Duration.ofHours(1)));
            passwordResetTokenRepository.save(resetToken);

            outboxEmailService.enqueuePasswordResetEmail(user.getEmail(), resetToken.getToken());
        });
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        var resetToken = passwordResetTokenRepository.findByToken(request.token())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired reset token"));

        if (resetToken.getExpiresAt().isBefore(Instant.now())) {
            passwordResetTokenRepository.delete(resetToken);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired reset token");
        }

        var user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        passwordResetTokenRepository.delete(resetToken);
        refreshTokenRepository.deleteByUser(user);
    }

    private LoginResult buildLoginResult(User user) {
        var accessToken = jwtService.generateAccessToken(user.getEmail());
        var opaqueRefresh = generateSecureToken();

        var refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setToken(opaqueRefresh);
        refreshToken.setExpiresAt(Instant.now().plus(jwtService.getRefreshTokenExpiry()));
        refreshTokenRepository.save(refreshToken);

        return new LoginResult(accessToken, opaqueRefresh);
    }

    private String generateSecureToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
