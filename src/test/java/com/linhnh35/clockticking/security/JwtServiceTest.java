package com.linhnh35.clockticking.security;

import com.linhnh35.clockticking.config.JwtProperties;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final String SECRET = "bv4MWNW7faDn1MsB44PUhgNbns3JrQbcHWz8w8YkHm0=";
    private static final String EMAIL = "user@example.com";

    private final JwtService jwtService = new JwtService(
            new JwtProperties(SECRET, Duration.ofMinutes(15), Duration.ofDays(7))
    );

    @Test
    void generateAccessToken_returnsNonEmptyString() {
        assertThat(jwtService.generateAccessToken(EMAIL)).isNotBlank();
    }

    @Test
    void generateRefreshToken_returnsNonEmptyString() {
        assertThat(jwtService.generateRefreshToken(EMAIL)).isNotBlank();
    }

    @Test
    void extractEmail_accessToken_returnsCorrectEmail() {
        var token = jwtService.generateAccessToken(EMAIL);
        assertThat(jwtService.extractEmail(token)).isEqualTo(EMAIL);
    }

    @Test
    void extractEmail_refreshToken_returnsCorrectEmail() {
        var token = jwtService.generateRefreshToken(EMAIL);
        assertThat(jwtService.extractEmail(token)).isEqualTo(EMAIL);
    }

    @Test
    void isValid_validAccessToken_returnsTrue() {
        var token = jwtService.generateAccessToken(EMAIL);
        assertThat(jwtService.isValid(token)).isTrue();
    }

    @Test
    void isValid_validRefreshToken_returnsTrue() {
        var token = jwtService.generateRefreshToken(EMAIL);
        assertThat(jwtService.isValid(token)).isTrue();
    }

    @Test
    void isValid_garbageString_returnsFalse() {
        assertThat(jwtService.isValid("not.a.jwt")).isFalse();
    }

    @Test
    void isValid_tamperedPayload_returnsFalse() {
        var token = jwtService.generateAccessToken(EMAIL);
        var parts = token.split("\\.");
        var tampered = parts[0] + "." + parts[1] + "TAMPERED." + parts[2];
        assertThat(jwtService.isValid(tampered)).isFalse();
    }

    @Test
    void isValid_expiredToken_returnsFalse() {
        var past = Instant.now().minusSeconds(60);
        var expiredToken = Jwts.builder()
                .subject(EMAIL)
                .claim("type", "access")
                .issuedAt(Date.from(past.minusSeconds(60)))
                .expiration(Date.from(past))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET)))
                .compact();
        assertThat(jwtService.isValid(expiredToken)).isFalse();
    }

    @Test
    void isAccessToken_accessToken_returnsTrue() {
        var token = jwtService.generateAccessToken(EMAIL);
        assertThat(jwtService.isAccessToken(token)).isTrue();
    }

    @Test
    void isAccessToken_refreshToken_returnsFalse() {
        var token = jwtService.generateRefreshToken(EMAIL);
        assertThat(jwtService.isAccessToken(token)).isFalse();
    }
}
