package com.linhnh35.clockticking.service;

import com.linhnh35.clockticking.dto.CreateCountdownRequest;
import com.linhnh35.clockticking.dto.CountdownResponse;
import com.linhnh35.clockticking.model.Countdown;
import com.linhnh35.clockticking.repository.CountdownRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class CountdownService {

    private final CountdownRepository countdownRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public CountdownService(CountdownRepository countdownRepository) {
        this.countdownRepository = countdownRepository;
    }

    public CountdownResponse create(CreateCountdownRequest request) {
        var countdown = new Countdown();
        countdown.setPublicSlug(generateUniqueSlug());
        countdown.setEditToken(generateEditToken());
        countdown.setTitle(request.title());
        countdown.setTargetDatetime(parseTargetDatetime(request.targetDatetime(), request.timezone()));
        countdown.setTimezone(request.timezone() != null ? request.timezone() : "UTC");
        countdown.setDescription(request.description());
        countdown.setTheme(request.theme() != null ? request.theme() : "minimal-light");

        var saved = countdownRepository.save(countdown);
        return toResponse(saved, true);
    }

    public CountdownResponse getBySlug(String slug) {
        var countdown = countdownRepository.findByPublicSlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return toResponse(countdown, false);
    }

    private CountdownResponse toResponse(Countdown c, boolean includeEditToken) {
        return new CountdownResponse(
                c.getPublicSlug(),
                includeEditToken ? c.getEditToken() : null,
                c.getTitle(),
                c.getTargetDatetime(),
                c.getTimezone(),
                c.getDescription(),
                c.getTheme(),
                c.getCustomLinks(),
                c.getSocialLinks(),
                c.getCreatedAt(),
                c.getUpdatedAt()
        );
    }

    private java.time.Instant parseTargetDatetime(String datetimeStr, String timezoneStr) {
        var zone = ZoneId.of(timezoneStr != null ? timezoneStr : "UTC");
        return LocalDateTime.parse(datetimeStr).atZone(zone).toInstant();
    }

    private String generateUniqueSlug() {
        String slug;
        do {
            slug = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        } while (countdownRepository.existsByPublicSlug(slug));
        return slug;
    }

    private String generateEditToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
