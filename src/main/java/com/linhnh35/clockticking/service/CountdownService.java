package com.linhnh35.clockticking.service;

import com.linhnh35.clockticking.dto.CountdownResponse;
import com.linhnh35.clockticking.dto.CreateCountdownRequest;
import com.linhnh35.clockticking.dto.UpdateCountdownRequest;
import com.linhnh35.clockticking.mapper.CountdownMapper;
import com.linhnh35.clockticking.model.Countdown;
import com.linhnh35.clockticking.repository.CountdownRepository;
import com.linhnh35.clockticking.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class CountdownService {

    private final CountdownRepository countdownRepository;
    private final CountdownMapper countdownMapper;
    private final UserRepository userRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public CountdownService(CountdownRepository countdownRepository, CountdownMapper countdownMapper,
                            UserRepository userRepository) {
        this.countdownRepository = countdownRepository;
        this.countdownMapper = countdownMapper;
        this.userRepository = userRepository;
    }

    public CountdownResponse create(CreateCountdownRequest request, String ownerEmail) {
        var countdown = new Countdown();
        countdown.setPublicSlug(generateUniqueSlug());
        if (ownerEmail != null) {
            var user = userRepository.findByEmail(ownerEmail)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
            countdown.setOwnerId(user.getId());
        } else {
            countdown.setEditToken(generateEditToken());
        }
        countdown.setTitle(request.title());
        countdown.setTargetDatetime(parseTargetDatetime(request.targetDatetime(), request.timezone()));
        countdown.setTimezone(request.timezone() != null ? request.timezone() : "UTC");
        countdown.setDescription(request.description());
        countdown.setTheme(request.theme() != null ? request.theme() : "dusk");
        countdown.setCustomLinks(countdownMapper.toEntity(request.customLinks()));
        countdown.setSocialLinks(countdownMapper.toEntity(request.socialLinks()));

        var saved = countdownRepository.save(countdown);
        return toResponse(saved, ownerEmail == null);
    }

    public CountdownResponse getBySlug(String slug) {
        var countdown = countdownRepository.findByPublicSlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return toResponse(countdown, false);
    }

    public CountdownResponse getForEdit(String slug, String token, String ownerEmail) {
        var countdown = countdownRepository.findByPublicSlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        validateAccess(countdown, token, ownerEmail);
        return toResponse(countdown, ownerEmail == null);
    }

    public CountdownResponse update(String slug, UpdateCountdownRequest request, String ownerEmail) {
        var countdown = countdownRepository.findByPublicSlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        validateAccess(countdown, request.editToken(), ownerEmail);

        countdown.setTitle(request.title());
        countdown.setTargetDatetime(parseTargetDatetime(request.targetDatetime(), request.timezone()));
        countdown.setTimezone(request.timezone() != null ? request.timezone() : "UTC");
        countdown.setDescription(request.description());
        if (request.theme() != null) {
            countdown.setTheme(request.theme());
        }
        countdown.setCustomLinks(countdownMapper.toEntity(request.customLinks()));
        countdown.setSocialLinks(countdownMapper.toEntity(request.socialLinks()));

        var saved = countdownRepository.save(countdown);
        return toResponse(saved, ownerEmail == null);
    }

    public void delete(String slug, String editToken, String ownerEmail) {
        var countdown = countdownRepository.findByPublicSlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        validateAccess(countdown, editToken, ownerEmail);
        countdownRepository.delete(countdown);
    }

    public List<CountdownResponse> listByOwner(String ownerEmail) {
        var user = userRepository.findByEmail(ownerEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        return countdownRepository.findByOwnerIdOrderByTargetDatetimeAsc(user.getId())
                .stream()
                .map(c -> toResponse(c, false))
                .toList();
    }

    private void validateAccess(Countdown countdown, String editToken, String ownerEmail) {
        if (ownerEmail != null) {
            var user = userRepository.findByEmail(ownerEmail)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
            if (countdown.getOwnerId() == null || !countdown.getOwnerId().equals(user.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this countdown");
            }
            return;
        }
        if (editToken == null || !editToken.equals(countdown.getEditToken())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Invalid or expired edit token");
        }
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
                countdownMapper.toDto(c.getCustomLinks()),
                countdownMapper.toDto(c.getSocialLinks()),
                c.getCreatedAt(),
                c.getUpdatedAt()
        );
    }

    private java.time.Instant parseTargetDatetime(LocalDateTime datetime, String timezoneStr) {
        var zone = ZoneId.of(timezoneStr != null ? timezoneStr : "UTC");
        return datetime.atZone(zone).toInstant();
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
