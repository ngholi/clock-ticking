package com.linhnh35.clockticking.dto;

import java.time.Instant;

public record CountdownResponse(
        String publicSlug,
        String editToken,
        String title,
        Instant targetDatetime,
        String timezone,
        String description,
        String theme,
        String customLinks,
        String socialLinks,
        Instant createdAt,
        Instant updatedAt
) {}
