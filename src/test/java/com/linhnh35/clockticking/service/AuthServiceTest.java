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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private EmailVerificationTokenRepository tokenRepository;
    @Mock private OutboxEmailService outboxEmailService;
    @Mock private JwtService jwtService;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private PasswordResetTokenRepository passwordResetTokenRepository;

    @InjectMocks
    private AuthService authService;

    // ── register ─────────────────────────────────────────────────────────────

    @Test
    void register_newEmail_savesUserAndTokenAndSendsEmail() {
        when(userRepository.existsByEmail("new@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secret")).thenReturn("hashed");

        authService.register(new RegisterRequest("new@example.com", "secret"));

        var userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getEmail()).isEqualTo("new@example.com");
        assertThat(userCaptor.getValue().getPasswordHash()).isEqualTo("hashed");
        assertThat(userCaptor.getValue().isEmailVerified()).isFalse();

        var tokenCaptor = ArgumentCaptor.forClass(EmailVerificationToken.class);
        verify(tokenRepository).save(tokenCaptor.capture());
        assertThat(tokenCaptor.getValue().getToken()).isNotBlank();
        assertThat(tokenCaptor.getValue().getExpiresAt()).isAfter(Instant.now());

        verify(outboxEmailService).enqueueVerificationEmail(eq("new@example.com"), anyString());
    }

    @Test
    void register_duplicateEmail_throwsConflictWithoutSaving() {
        when(userRepository.existsByEmail("taken@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("taken@example.com", "secret")))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT));

        verify(userRepository, never()).save(any());
        verify(tokenRepository, never()).save(any());
        verify(outboxEmailService, never()).enqueueVerificationEmail(anyString(), anyString());
    }

    // ── verifyEmail ───────────────────────────────────────────────────────────

    @Test
    void verifyEmail_validToken_setsEmailVerifiedAndDeletesToken() {
        var user = new User();
        user.setEmail("user@example.com");
        user.setEmailVerified(false);

        var token = new EmailVerificationToken();
        token.setUser(user);
        token.setToken("valid-token");
        token.setExpiresAt(Instant.now().plusSeconds(3600));

        when(tokenRepository.findByToken("valid-token")).thenReturn(Optional.of(token));

        authService.verifyEmail("valid-token");

        assertThat(user.isEmailVerified()).isTrue();
        verify(userRepository).save(user);
        verify(tokenRepository).delete(token);
    }

    @Test
    void verifyEmail_tokenNotFound_throwsNotFound() {
        when(tokenRepository.findByToken("bad-token")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.verifyEmail("bad-token"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void verifyEmail_expiredToken_throwsBadRequest() {
        var token = new EmailVerificationToken();
        token.setToken("expired-token");
        token.setExpiresAt(Instant.now().minusSeconds(3600));
        token.setUser(new User());

        when(tokenRepository.findByToken("expired-token")).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> authService.verifyEmail("expired-token"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.BAD_REQUEST));

        verify(userRepository, never()).save(any());
        verify(tokenRepository, never()).delete(any());
    }

    // ── login ─────────────────────────────────────────────────────────────────

    @Test
    void login_validCredentials_returnsAccessTokenAndSavesRefreshToken() {
        var user = verifiedUser("user@example.com", "hashed");
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret", "hashed")).thenReturn(true);
        when(jwtService.generateAccessToken("user@example.com")).thenReturn("access-token");
        when(jwtService.getRefreshTokenExpiry()).thenReturn(Duration.ofDays(7));

        var result = authService.login(new LoginRequest("user@example.com", "secret"));

        assertThat(result.accessToken()).isEqualTo("access-token");
        assertThat(result.refreshToken()).isNotBlank().hasSize(64);

        var captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());
        assertThat(captor.getValue().getToken()).isEqualTo(result.refreshToken());
        assertThat(captor.getValue().getExpiresAt()).isAfter(Instant.now());
    }

    @Test
    void login_userNotFound_throwsUnauthorized() {
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("nobody@example.com", "secret")))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void login_wrongPassword_throwsUnauthorized() {
        var user = verifiedUser("user@example.com", "hashed");
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("user@example.com", "wrong")))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void login_emailNotVerified_throwsForbidden() {
        var user = new User();
        user.setEmail("user@example.com");
        user.setPasswordHash("hashed");
        user.setEmailVerified(false);
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret", "hashed")).thenReturn(true);

        assertThatThrownBy(() -> authService.login(new LoginRequest("user@example.com", "secret")))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.FORBIDDEN));
    }

    // ── refresh ───────────────────────────────────────────────────────────────

    @Test
    void refresh_validToken_returnsNewPairDeletesOldAndSavesNew() {
        var user = verifiedUser("user@example.com", "hashed");
        var stored = storedRefreshToken("old-token", user, Instant.now().plusSeconds(3600));

        when(refreshTokenRepository.findByToken("old-token")).thenReturn(Optional.of(stored));
        when(jwtService.generateAccessToken("user@example.com")).thenReturn("new-access-token");
        when(jwtService.getRefreshTokenExpiry()).thenReturn(Duration.ofDays(7));

        var result = authService.refresh("old-token");

        assertThat(result.accessToken()).isEqualTo("new-access-token");
        assertThat(result.refreshToken()).isNotBlank().isNotEqualTo("old-token");
        verify(refreshTokenRepository).delete(stored);
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void refresh_tokenNotFound_throwsUnauthorized() {
        when(refreshTokenRepository.findByToken("bad-token")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.refresh("bad-token"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void refresh_expiredToken_throwsUnauthorizedAndDeletesToken() {
        var stored = storedRefreshToken("expired-token", new User(), Instant.now().minusSeconds(3600));
        when(refreshTokenRepository.findByToken("expired-token")).thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> authService.refresh("expired-token"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));

        verify(refreshTokenRepository).delete(stored);
    }

    // ── logout ────────────────────────────────────────────────────────────────

    @Test
    void logout_validToken_deletesToken() {
        var stored = storedRefreshToken("valid-token", new User(), Instant.now().plusSeconds(3600));
        when(refreshTokenRepository.findByToken("valid-token")).thenReturn(Optional.of(stored));

        authService.logout("valid-token");

        verify(refreshTokenRepository).delete(stored);
    }

    @Test
    void logout_unknownToken_doesNothing() {
        when(refreshTokenRepository.findByToken("unknown-token")).thenReturn(Optional.empty());

        authService.logout("unknown-token");

        verify(refreshTokenRepository, never()).delete(any());
    }

    // ── forgotPassword ────────────────────────────────────────────────────────

    @Test
    void forgotPassword_knownEmail_savesResetTokenAndSendsEmail() {
        var user = verifiedUser("user@example.com", "hashed");
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));

        authService.forgotPassword(new ForgotPasswordRequest("user@example.com"));

        verify(passwordResetTokenRepository).deleteByUser(user);
        var captor = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(passwordResetTokenRepository).save(captor.capture());
        assertThat(captor.getValue().getToken()).isNotBlank().hasSize(64);
        assertThat(captor.getValue().getExpiresAt()).isAfter(Instant.now());
        verify(outboxEmailService).enqueuePasswordResetEmail(eq("user@example.com"), anyString());
    }

    @Test
    void forgotPassword_unknownEmail_doesNothing() {
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        authService.forgotPassword(new ForgotPasswordRequest("nobody@example.com"));

        verify(passwordResetTokenRepository, never()).save(any());
        verify(outboxEmailService, never()).enqueuePasswordResetEmail(anyString(), anyString());
    }

    // ── resetPassword ─────────────────────────────────────────────────────────

    @Test
    void resetPassword_validToken_updatesPasswordDeletesTokenAndInvalidatesSessions() {
        var user = verifiedUser("user@example.com", "old-hash");
        var resetToken = passwordResetToken("valid-token", user, Instant.now().plusSeconds(3600));
        when(passwordResetTokenRepository.findByToken("valid-token")).thenReturn(Optional.of(resetToken));
        when(passwordEncoder.encode("new-password")).thenReturn("new-hash");

        authService.resetPassword(new ResetPasswordRequest("valid-token", "new-password"));

        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
        verify(userRepository).save(user);
        verify(passwordResetTokenRepository).delete(resetToken);
        verify(refreshTokenRepository).deleteByUser(user);
    }

    @Test
    void resetPassword_tokenNotFound_throwsBadRequest() {
        when(passwordResetTokenRepository.findByToken("bad-token")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.resetPassword(new ResetPasswordRequest("bad-token", "new-pass")))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.BAD_REQUEST));

        verify(userRepository, never()).save(any());
    }

    @Test
    void resetPassword_expiredToken_throwsBadRequestAndDeletesToken() {
        var resetToken = passwordResetToken("expired-token", new User(), Instant.now().minusSeconds(3600));
        when(passwordResetTokenRepository.findByToken("expired-token")).thenReturn(Optional.of(resetToken));

        assertThatThrownBy(() -> authService.resetPassword(new ResetPasswordRequest("expired-token", "new-pass")))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.BAD_REQUEST));

        verify(passwordResetTokenRepository).delete(resetToken);
        verify(userRepository, never()).save(any());
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private User verifiedUser(String email, String hash) {
        var user = new User();
        user.setEmail(email);
        user.setPasswordHash(hash);
        user.setEmailVerified(true);
        return user;
    }

    private RefreshToken storedRefreshToken(String tokenValue, User user, Instant expiresAt) {
        var token = new RefreshToken();
        token.setToken(tokenValue);
        token.setUser(user);
        token.setExpiresAt(expiresAt);
        return token;
    }

    private PasswordResetToken passwordResetToken(String tokenValue, User user, Instant expiresAt) {
        var token = new PasswordResetToken();
        token.setToken(tokenValue);
        token.setUser(user);
        token.setExpiresAt(expiresAt);
        return token;
    }
}
