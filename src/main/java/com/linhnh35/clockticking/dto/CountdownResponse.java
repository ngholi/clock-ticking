package com.linhnh35.clockticking.dto;

import java.time.Instant;
import java.util.List;

public record CountdownResponse(
        String publicSlug,
        String editToken,
        String title,
        Instant targetDatetime,
        String timezone,
        String description,
        String theme,
        List<LinkDto> customLinks,
        SocialLinksDto socialLinks,
        Instant createdAt,
        Instant updatedAt
) {}
